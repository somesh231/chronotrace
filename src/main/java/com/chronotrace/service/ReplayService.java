package com.chronotrace.service;

import com.chronotrace.entity.ReplayHistory;
import com.chronotrace.entity.RequestTrace;

import com.chronotrace.repository.ReplayHistoryRepository;
import com.chronotrace.repository.RequestTraceRepository;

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

import java.util.List;
import java.util.Optional;

import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReplayService {

    private final RequestTraceRepository
            requestTraceRepository;

    private final ReplayHistoryRepository
            replayHistoryRepository;

    private final ReplaySafetyValidator
            replaySafetyValidator;

    private final HttpClient replayHttpClient;

    private static final String BASE_URL =
            "http://127.0.0.1:8080";

    private static final int TRACE_LOOKUP_ATTEMPTS = 20;

    private static final long TRACE_LOOKUP_DELAY_MS = 200;

    private final Semaphore replaySlots =
            new Semaphore(2);

    public ReplayHistory replayRequest(
            String originalTraceId
    ) {

        RequestTrace originalTrace =
                requestTraceRepository
                        .findByTraceId(originalTraceId)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Original trace not found"
                                )
                        );

        replaySafetyValidator.validate(originalTrace);

        if (!replaySlots.tryAcquire()) {

            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Too many concurrent replay requests"
            );
        }

        try {

            return executeReplay(originalTrace);

        } finally {

            replaySlots.release();
        }
    }

    private ReplayHistory executeReplay(
            RequestTrace originalTrace
    ) {

        ReplayHistory history = ReplayHistory.builder()

                .originalTraceId(
                        originalTrace.getTraceId()
                )

                .requestMethod(
                        originalTrace.getRequestMethod()
                )

                .requestUri(
                        originalTrace.getRequestUri()
                )

                .originalStatus(
                        originalTrace.getResponseStatus()
                )

                .originalExecutionTime(
                        originalTrace.getExecutionTime()
                )

                .replayedAt(Instant.now())

                .build();

        try {

            URI uri = URI.create(
                    BASE_URL + originalTrace.getRequestUri()
            );

            HttpRequest request =
                    HttpRequest.newBuilder()

                            .uri(uri)

                            .timeout(
                                    Duration.ofSeconds(10)
                            )

                            .header(
                                    "Accept",
                                    "application/json"
                            )

                            .GET()

                            .build();

            log.info(
                    "Replaying trace {} for {}",
                    originalTrace.getTraceId(),
                    originalTrace.getRequestUri()
            );

            long startTime = System.nanoTime();

            HttpResponse<Void> response =
                    replayHttpClient.send(
                            request,
                            HttpResponse.BodyHandlers.discarding()
                    );

            long clientExecutionTime =
                    TimeUnit.NANOSECONDS.toMillis(
                            System.nanoTime() - startTime
                    );

            history.setClientExecutionTime(
                    clientExecutionTime
            );

            history.setReplayStatus(
                    response.statusCode()
            );

            String replayTraceId =
                    response.headers()
                            .firstValue("X-Trace-Id")
                            .orElse(null);

            history.setReplayTraceId(replayTraceId);

            if (replayTraceId == null) {

                history.setResult("TRACE_UNAVAILABLE");

                history.setErrorMessage(
                        "Replay response did not contain X-Trace-Id"
                );

            } else {

                Optional<RequestTrace> replayTrace =
                        waitForTrace(replayTraceId);

                if (replayTrace.isPresent()) {

                    comparePerformance(
                            originalTrace,
                            replayTrace.get(),
                            history
                    );

                } else {

                    history.setResult("TRACE_PENDING");

                    history.setErrorMessage(
                            "Replay trace was not persisted within the lookup window"
                    );
                }
            }

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            history.setResult("INTERRUPTED");

            history.setErrorMessage(
                    "Replay operation interrupted"
            );

        } catch (IOException exception) {

            history.setResult("REPLAY_FAILED");

            history.setErrorMessage(
                    exception.getClass().getSimpleName()
            );

            log.error(
                    "Replay failed for trace {}",
                    originalTrace.getTraceId(),
                    exception
            );
        }

        return replayHistoryRepository.save(history);
    }

    private Optional<RequestTrace> waitForTrace(
            String traceId
    ) throws InterruptedException {

        for (
                int attempt = 0;
                attempt < TRACE_LOOKUP_ATTEMPTS;
                attempt++
        ) {

            Optional<RequestTrace> trace =
                    requestTraceRepository.findByTraceId(
                            traceId
                    );

            if (trace.isPresent()) {
                return trace;
            }

            if (attempt < TRACE_LOOKUP_ATTEMPTS - 1) {

                Thread.sleep(
                        TRACE_LOOKUP_DELAY_MS
                );
            }
        }

        return Optional.empty();
    }

    private void comparePerformance(
            RequestTrace original,
            RequestTrace replay,
            ReplayHistory history
    ) {

        long originalTime =
                original.getExecutionTime();

        long replayTime =
                replay.getExecutionTime();

        long difference =
                originalTime - replayTime;

        history.setReplayExecutionTime(replayTime);

        history.setTimeDifference(difference);

        if (originalTime > 0) {

            double improvement =
                    (difference / (double) originalTime)
                            * 100.0;

            history.setImprovementPercentage(
                    Math.round(improvement * 100.0) / 100.0
            );
        }

        if (
                original.getResponseStatus() !=
                        replay.getResponseStatus() ||

                        replay.getResponseStatus() !=
                                history.getReplayStatus()
        ) {

            history.setResult("STATUS_CHANGED");

        } else if (original.isFailed() || replay.isFailed()) {

            history.setResult("FAILED_REQUEST_REPRODUCED");

        } else if (difference > 0) {

            history.setResult("IMPROVED");

        } else if (difference < 0) {

            history.setResult("REGRESSED");

        } else {

            history.setResult("UNCHANGED");
        }
    }

    public List<ReplayHistory> getReplayHistory() {

        return replayHistoryRepository
                .findTop100ByOrderByReplayedAtDesc();
    }

    public List<ReplayHistory> getHistoryByTraceId(
            String traceId
    ) {

        return replayHistoryRepository
                .findTop100ByOriginalTraceIdOrderByReplayedAtDesc(
                        traceId
                );
    }

    public ReplayHistory getReplayById(Long id) {

        return replayHistoryRepository
                .findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Replay history not found"
                        )
                );
    }
}