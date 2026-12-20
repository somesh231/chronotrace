package com.chronotrace.dto.ai;

import java.util.List;

public record AIAnalysisResponse(

        String summary,

        String primarySuspect,

        String confidence,

        List<String> observedFacts,

        List<String> potentialCauses,

        List<AIRecommendation> recommendations,

        List<String> limitations,

        List<String> verificationSteps

) {
}