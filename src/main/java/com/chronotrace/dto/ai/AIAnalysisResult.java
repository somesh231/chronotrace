package com.chronotrace.dto.ai;

import java.time.Instant;

public record AIAnalysisResult(

        String analysisId,

        String source,

        String provider,

        String model,

        String status,

        String promptVersion,

        Integer inputTokens,

        Integer outputTokens,

        Integer totalTokens,

        Long aiResponseTime,

        String fallbackReason,

        RootCauseReport rootCauseReport,

        AIAnalysisResponse analysis,

        Instant generatedAt

) {
}