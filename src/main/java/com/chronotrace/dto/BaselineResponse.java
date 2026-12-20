package com.chronotrace.dto;

import java.time.Instant;

public record BaselineResponse(

        String baselineId,

        String name,

        String benchmarkId,

        String endpoint,

        String requestMethod,

        double regressionThreshold,

        Double averageLatency,

        Double p95,

        Double p99,

        Instant createdAt

) {
}