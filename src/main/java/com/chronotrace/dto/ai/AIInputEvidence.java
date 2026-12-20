package com.chronotrace.dto.ai;

import java.util.List;

public record AIInputEvidence(

        String endpoint,

        String regressionStatus,

        String analysisStatus,

        String evidenceQuality,

        Double baselineAverageLatency,

        Double currentAverageLatency,

        Double additionalRequestLatency,

        Double regressionPercentage,

        int baselineAnalysedSamples,

        int currentAnalysedSamples,

        double baselineEvidenceCoverage,

        double currentEvidenceCoverage,

        MethodRegression primaryCandidate,

        List<MethodRegression> methodRegressions,

        int omittedMethodCount

) {
}