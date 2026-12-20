package com.chronotrace.dto;

public record BenchmarkStatistics(

        int totalRequests,

        int successfulRequests,

        int failedRequests,

        int measuredRequests,

        double successRate,

        double errorRate,

        Double average,

        Long minimum,

        Long maximum,

        Double p50,

        Double p95,

        Double p99,

        Double standardDeviation

) {
}