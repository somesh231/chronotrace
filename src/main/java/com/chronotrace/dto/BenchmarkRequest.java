package com.chronotrace.dto;

public record BenchmarkRequest(

        String endpoint,

        int iterations,

        int warmupRuns

) {
}