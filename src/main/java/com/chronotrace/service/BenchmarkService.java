package com.chronotrace.service;

import com.chronotrace.dto.BenchmarkRequest;
import com.chronotrace.dto.BenchmarkResponse;
import com.chronotrace.dto.BenchmarkSample;
import com.chronotrace.dto.BenchmarkStatistics;
import com.chronotrace.entity.RequestTrace;
import com.chronotrace.repository.RequestTraceRepository;
import com.chronotrace.util.BenchmarkStatisticsCalculator;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class BenchmarkService {

    private final HttpClient replayHttpClient;

    private final RequestTraceRepository requestTraceRepository;

    private static final String BASE_URL =
            "http://127.0.0.1:8080";

    private static final int MAX_ITERATIONS = 100;

    private static final int MAX_WARMUP_RUNS = 10;

    private static final int TRACE_LOOKUP_ATTEMPTS = 20;

    private static final long TRACE_LOOKUP_DELAY = 200;

    private static final Set<String> ALLOWED_ENDPOINTS =
            Set.of(
                    "/api/demo/fast",
                    "/api/demo/slow",
                    "/api/demo/orders",
                    "/api/demo/error"
            );

    private final Semaphore benchmarkSlot =
            new Semaphore(1);

    public BenchmarkResponse runBenchmark(
            BenchmarkRequest request
    ) {

        validateRequest(request);

        if (!benchmarkSlot.tryAcquire()) {

            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Another benchmark is already running"
            );
        }

        try {

            return executeBenchmark(request);

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Benchmark execution interrupted",
                    e
            );

        } finally {

            benchmarkSlot.release();
        }
    }

    private BenchmarkResponse executeBenchmark(
            BenchmarkRequest request
    ) throws InterruptedException {

        String benchmarkId =
                UUID.randomUUID().toString();

        Instant startedAt = Instant.now();

        long startTime = System.nanoTime();

        int warmupFailures = 0;

        log.info(
                "Starting benchmark {} for {}",
                benchmarkId,
                request.endpoint()
        );

        // Phase 1: Execute warm-up requests.

        for (int i = 1; i <= request.warmupRuns(); i++) {

            BenchmarkSample warmupSample =
                    executeRequest(
                            request.endpoint(),
                            i
                    );

            if (!warmupSample.successful()) {
                warmupFailures++;
            }

            log.debug(
                    "Warm-up {}/{} completed",
                    i,
                    request.warmupRuns()
            );
        }

        // Phase 2: Execute measured requests.

        List<BenchmarkSample> samples =
                new ArrayList<>(request.iterations());

        for (int i = 1; i <= request.iterations(); i++) {

            BenchmarkSample sample =
                    executeRequest(
                            request.endpoint(),
                            i
                    );

            samples.add(sample);

            log.info(
                    "Benchmark {} iteration {}/{}: {} ms",
                    benchmarkId,
                    i,
                    request.iterations(),
                    sample.executionTime()
            );
        }

        // Phase 3: Calculate statistical metrics.

        BenchmarkStatistics statistics =
                BenchmarkStatisticsCalculator.calculate(
                        samples
                );

        Instant completedAt = Instant.now();

        long totalExecutionTime =
                TimeUnit.NANOSECONDS.toMillis(
                        System.nanoTime() - startTime
                );

        String status;

        if (statistics.successfulRequests() == 0) {

            status = "FAILED";

        } else if (
                statistics.failedRequests() > 0 ||
                        statistics.measuredRequests()
                                < statistics.successfulRequests()
        ) {

            status = "COMPLETED_WITH_ERRORS";

        } else {

            status = "COMPLETED";
        }

        log.info(
                "Benchmark {} finished with status {}",
                benchmarkId,
                status
        );

        return new BenchmarkResponse(

                benchmarkId,

                request.endpoint(),

                "GET",

                request.iterations(),

                request.warmupRuns(),

                warmupFailures,

                startedAt,

                completedAt,

                totalExecutionTime,

                status,

                statistics,

                List.copyOf(samples)

        );
    }

    private BenchmarkSample executeRequest(

            String endpoint,

            int iteration

    ) throws InterruptedException {

        HttpRequest httpRequest = HttpRequest.newBuilder()

                .uri(URI.create(BASE_URL + endpoint))

                .timeout(Duration.ofSeconds(10))

                .header("Accept", "application/json")

                .GET()

                .build();

        try {

            HttpResponse<Void> response =
                    replayHttpClient.send(

                            httpRequest,

                            HttpResponse.BodyHandlers.discarding()

                    );

            int responseStatus = response.statusCode();

            boolean httpSuccessful =
                    responseStatus >= 200 &&
                            responseStatus < 300;

            String traceId = response.headers()

                    .firstValue("X-Trace-Id")

                    .orElse(null);

            if (traceId == null) {

                return new BenchmarkSample(

                        iteration,

                        null,

                        responseStatus,

                        httpSuccessful,

                        null,

                        "Trace ID not available"

                );
            }

            Optional<RequestTrace> trace =
                    waitForTrace(traceId);

            if (trace.isEmpty()) {

                return new BenchmarkSample(

                        iteration,

                        null,

                        responseStatus,

                        httpSuccessful,

                        traceId,

                        "Recorded trace not available"

                );
            }

            RequestTrace recordedTrace = trace.get();

            boolean successful =
                    httpSuccessful &&
                            !recordedTrace.isFailed() &&
                            recordedTrace.getResponseStatus()
                                    == responseStatus;

            return new BenchmarkSample(

                    iteration,

                    recordedTrace.getExecutionTime(),

                    responseStatus,

                    successful,

                    traceId,

                    successful
                            ? null
                            : "Request failed or status mismatch"

            );

        } catch (IOException e) {

            log.warn(
                    "Benchmark iteration {} failed: {}",
                    iteration,
                    e.getMessage()
            );

            return new BenchmarkSample(

                    iteration,

                    null,

                    null,

                    false,

                    null,

                    e.getClass().getSimpleName()

            );
        }
    }

    private Optional<RequestTrace> waitForTrace(
            String traceId
    ) throws InterruptedException {

        for (int attempt = 0;
             attempt < TRACE_LOOKUP_ATTEMPTS;
             attempt++) {

            Optional<RequestTrace> trace =
                    requestTraceRepository.findByTraceId(
                            traceId
                    );

            if (trace.isPresent()) {

                return trace;
            }

            if (attempt < TRACE_LOOKUP_ATTEMPTS - 1) {

                Thread.sleep(TRACE_LOOKUP_DELAY);
            }
        }

        return Optional.empty();
    }

    private void validateRequest(
            BenchmarkRequest request
    ) {

        if (request == null ||
                request.endpoint() == null ||
                !ALLOWED_ENDPOINTS.contains(
                        request.endpoint()
                )) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Endpoint is not allowed for benchmarking"
            );
        }

        if (request.iterations() < 1 ||
                request.iterations() > MAX_ITERATIONS) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Iterations must be between 1 and 100"
            );
        }

        if (request.warmupRuns() < 0 ||
                request.warmupRuns() > MAX_WARMUP_RUNS) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Warm-up runs must be between 0 and 10"
            );
        }
    }
}