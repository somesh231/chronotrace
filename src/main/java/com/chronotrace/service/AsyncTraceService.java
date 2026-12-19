package com.chronotrace.service;

import com.chronotrace.dto.TraceEvent;
import com.chronotrace.entity.MethodTrace;
import com.chronotrace.entity.RequestTrace;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import java.util.concurrent.atomic.AtomicLong;

@Service
@RequiredArgsConstructor
@Slf4j
public class AsyncTraceService {

    private final TraceBatchWriter batchWriter;

    private static final int QUEUE_CAPACITY = 10000;

    private static final int BATCH_SIZE = 100;

    private final BlockingQueue<TraceEvent> queue =
            new LinkedBlockingQueue<>(QUEUE_CAPACITY);

    private final AtomicLong submittedEvents =
            new AtomicLong();

    private final AtomicLong processedEvents =
            new AtomicLong();

    private final AtomicLong droppedEvents =
            new AtomicLong();

    private final AtomicLong failedEvents =
            new AtomicLong();

    private final Object lifecycleLock = new Object();

    private volatile boolean running = true;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor(task ->
                    new Thread(task, "trace-worker")
            );

    @PostConstruct
    public void startWorker() {

        executor.submit(this::processQueue);

        log.info("ChronoTrace background worker started");
    }

    public void submitRequestTrace(RequestTrace trace) {

        submitEvent(
                new TraceEvent.RequestEvent(trace)
        );
    }

    public void submitMethodTrace(MethodTrace trace) {

        submitEvent(
                new TraceEvent.MethodEvent(trace)
        );
    }

    private void submitEvent(TraceEvent event) {

        synchronized (lifecycleLock) {

            if (!running || !queue.offer(event)) {

                long dropped = droppedEvents
                        .incrementAndGet();

                if (dropped == 1 || dropped % 1000 == 0) {

                    log.warn(
                            "Trace events dropped: {}",
                            dropped
                    );
                }

                return;
            }

            submittedEvents.incrementAndGet();
        }
    }

    private void processQueue() {

        while (running || !queue.isEmpty()) {

            List<TraceEvent> batch =
                    new ArrayList<>(BATCH_SIZE);

            try {

                TraceEvent firstEvent =
                        queue.poll(
                                500,
                                TimeUnit.MILLISECONDS
                        );

                if (firstEvent == null) {
                    continue;
                }

                batch.add(firstEvent);

                queue.drainTo(
                        batch,
                        BATCH_SIZE - 1
                );

                saveBatch(batch);

            } catch (InterruptedException exception) {

                failedEvents.addAndGet(batch.size());

                Thread.currentThread().interrupt();

                break;
            }
        }
    }

    private void saveBatch(List<TraceEvent> batch) {

        try {

            batchWriter.saveBatch(batch);

            processedEvents.addAndGet(batch.size());

            log.debug(
                    "Persisted {} trace events",
                    batch.size()
            );

        } catch (Exception exception) {

            failedEvents.addAndGet(batch.size());

            log.error(
                    "Failed to persist {} trace events",
                    batch.size(),
                    exception
            );
        }
    }

    public Map<String, Object> getQueueStats() {

        return Map.of(
                "queueSize", queue.size(),
                "queueCapacity", QUEUE_CAPACITY,
                "remainingCapacity",
                queue.remainingCapacity(),
                "batchSize", BATCH_SIZE,
                "submittedEvents", submittedEvents.get(),
                "processedEvents", processedEvents.get(),
                "droppedEvents", droppedEvents.get(),
                "failedEvents", failedEvents.get(),
                "running", running
        );
    }

    @PreDestroy
    public void shutdown() {

        log.info("Shutting down trace worker");

        synchronized (lifecycleLock) {

            running = false;
        }

        executor.shutdown();

        try {

            if (!executor.awaitTermination(
                    30, TimeUnit.SECONDS)) {

                executor.shutdownNow();

                log.warn(
                        "Trace worker shutdown timed out. Pending events: {}",
                        queue.size()
                );
            }

        } catch (InterruptedException exception) {

            executor.shutdownNow();

            Thread.currentThread().interrupt();
        }
    }
}