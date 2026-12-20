package com.chronotrace.dto;

import java.time.Instant;
import java.util.List;

public record RegressionReport(

        String baselineId,

        String baselineName,

        String baselineBenchmarkId,

        String currentBenchmarkId,

        String endpoint,

        double regressionThreshold,

        String status,

        String summary,

        List<MetricComparison> metrics,

        List<String> violations,

        Instant comparedAt

) {
}