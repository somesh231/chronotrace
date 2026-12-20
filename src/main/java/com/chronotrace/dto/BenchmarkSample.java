package com.chronotrace.dto;

public record BenchmarkSample(

        int iteration,

        Long executionTime,

        Integer responseStatus,

        boolean successful,

        String traceId,

        String errorMessage

) {

    public BenchmarkSample {

        if (iteration < 1) {
            throw new IllegalArgumentException(
                    "Iteration must be positive"
            );
        }

        if (executionTime != null && executionTime < 0) {
            throw new IllegalArgumentException(
                    "Execution time cannot be negative"
            );
        }
    }
}