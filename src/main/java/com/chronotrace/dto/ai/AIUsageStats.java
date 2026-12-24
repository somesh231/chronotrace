package com.chronotrace.dto.ai;

public record AIUsageStats(

        long totalAnalyses,

        long llmAnalyses,

        long fallbackAnalyses,

        long cacheHits,

        long totalInputTokens,

        long totalOutputTokens,

        long totalTokens,

        long estimatedTokensSaved,

        double cacheHitRate,

        Double averageAIResponseTime

) {
}