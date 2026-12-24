package com.chronotrace.dto.ai;

import java.time.Instant;

public record AIAnalysisHistoryResponse(

        String analysisId,

        String baselineId,

        String benchmarkId,

        String endpoint,

        String source,

        String provider,

        String model,

        String status,

        String promptVersion,

        Integer inputTokens,

        Integer outputTokens,

        Integer totalTokens,

        Long aiResponseTime,

        long cacheHits,

        boolean cacheValid,

        String fallbackReason,

        Instant createdAt,

        Instant lastAccessedAt

) {
}