package com.chronotrace.dto;

import java.time.Instant;
import java.util.List;

public record BenchmarkResponse(

        String benchmarkId,

        String endpoint,

        String requestMethod,

        int iterations,

        int warmupRuns,

        int warmupFailures,

        Instant startedAt,

        Instant completedAt,

        long totalExecutionTime,

        String status,

        BenchmarkStatistics statistics,

        List<BenchmarkSample> samples

) {
}