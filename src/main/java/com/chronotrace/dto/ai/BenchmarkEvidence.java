package com.chronotrace.dto.ai;

import java.util.List;

public record BenchmarkEvidence(

        String benchmarkId,

        String endpoint,

        int totalSamples,

        int successfulSamples,

        int analysedSamples,

        int skippedSamples,

        double evidenceCoveragePercentage,

        Double benchmarkAverageLatency,

        Double analysedAverageLatency,

        List<MethodEvidence> methods,

        List<String> warnings

) {
}