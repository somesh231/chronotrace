package com.chronotrace.service;

import com.chronotrace.dto.BenchmarkResponse;
import com.chronotrace.dto.BenchmarkSample;
import com.chronotrace.dto.BenchmarkStatistics;

import com.chronotrace.entity.BenchmarkRun;
import com.chronotrace.entity.BenchmarkSampleEntity;

import com.chronotrace.repository.BenchmarkRunRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BenchmarkHistoryService {

    private final BenchmarkRunRepository repository;

    @Transactional
    public BenchmarkResponse saveBenchmark(
            BenchmarkResponse response
    ) {

        BenchmarkStatistics statistics =
                response.statistics();

        BenchmarkRun benchmarkRun = BenchmarkRun.builder()

                .benchmarkId(response.benchmarkId())

                .endpoint(response.endpoint())

                .requestMethod(response.requestMethod())

                .iterations(response.iterations())

                .warmupRuns(response.warmupRuns())

                .warmupFailures(response.warmupFailures())

                .startedAt(response.startedAt())

                .completedAt(response.completedAt())

                .totalExecutionTime(
                        response.totalExecutionTime()
                )

                .status(response.status())

                .totalRequests(statistics.totalRequests())

                .successfulRequests(
                        statistics.successfulRequests()
                )

                .failedRequests(statistics.failedRequests())

                .measuredRequests(
                        statistics.measuredRequests()
                )

                .successRate(statistics.successRate())

                .errorRate(statistics.errorRate())

                .averageLatency(statistics.average())

                .minimumLatency(statistics.minimum())

                .maximumLatency(statistics.maximum())

                .p50(statistics.p50())

                .p95(statistics.p95())

                .p99(statistics.p99())

                .standardDeviation(
                        statistics.standardDeviation()
                )

                .build();

        for (BenchmarkSample sample : response.samples()) {

            BenchmarkSampleEntity entity =
                    BenchmarkSampleEntity.builder()

                            .iteration(sample.iteration())

                            .executionTime(
                                    sample.executionTime()
                            )

                            .responseStatus(
                                    sample.responseStatus()
                            )

                            .successful(sample.successful())

                            .traceId(sample.traceId())

                            .errorMessage(
                                    sample.errorMessage()
                            )

                            .build();

            benchmarkRun.addSample(entity);
        }

        BenchmarkRun savedRun =
                repository.save(benchmarkRun);

        return convertToResponse(savedRun);
    }

    @Transactional(readOnly = true)
    public List<BenchmarkResponse> getHistory() {

        return repository
                .findTop50ByOrderByStartedAtDesc()

                .stream()

                .map(this::convertToResponse)

                .toList();
    }

    @Transactional(readOnly = true)
    public List<BenchmarkResponse> getHistoryByEndpoint(
            String endpoint
    ) {

        return repository
                .findTop50ByEndpointOrderByStartedAtDesc(
                        endpoint
                )

                .stream()

                .map(this::convertToResponse)

                .toList();
    }

    @Transactional(readOnly = true)
    public BenchmarkResponse getBenchmark(
            String benchmarkId
    ) {

        BenchmarkRun run = repository
                .findByBenchmarkId(benchmarkId)

                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Benchmark not found"
                        )
                );

        return convertToResponse(run);
    }

    private BenchmarkResponse convertToResponse(
            BenchmarkRun run
    ) {

        BenchmarkStatistics statistics =
                new BenchmarkStatistics(

                        run.getTotalRequests(),

                        run.getSuccessfulRequests(),

                        run.getFailedRequests(),

                        run.getMeasuredRequests(),

                        run.getSuccessRate(),

                        run.getErrorRate(),

                        run.getAverageLatency(),

                        run.getMinimumLatency(),

                        run.getMaximumLatency(),

                        run.getP50(),

                        run.getP95(),

                        run.getP99(),

                        run.getStandardDeviation()

                );

        List<BenchmarkSample> samples =
                run.getSamples()

                        .stream()

                        .map(sample ->
                                new BenchmarkSample(

                                        sample.getIteration(),

                                        sample.getExecutionTime(),

                                        sample.getResponseStatus(),

                                        sample.isSuccessful(),

                                        sample.getTraceId(),

                                        sample.getErrorMessage()

                                )
                        )

                        .toList();

        return new BenchmarkResponse(

                run.getBenchmarkId(),

                run.getEndpoint(),

                run.getRequestMethod(),

                run.getIterations(),

                run.getWarmupRuns(),

                run.getWarmupFailures(),

                run.getStartedAt(),

                run.getCompletedAt(),

                run.getTotalExecutionTime(),

                run.getStatus(),

                statistics,

                samples

        );
    }
}