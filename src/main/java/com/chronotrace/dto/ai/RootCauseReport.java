package com.chronotrace.dto.ai;

import java.time.Instant;
import java.util.List;

public record RootCauseReport(

        String analysisId,

        String baselineId,

        String baselineName,

        String endpoint,

        String regressionStatus,

        String analysisStatus,

        String evidenceQuality,

        Double baselineAverageLatency,

        Double currentAverageLatency,

        Double additionalRequestLatency,

        Double regressionPercentage,

        MethodRegression primaryCandidate,

        List<MethodRegression> methodRegressions,

        BenchmarkEvidence baselineEvidence,

        BenchmarkEvidence currentEvidence,

        List<String> findings,

        List<String> recommendations,

        Instant analysedAt

) {
}