package com.chronotrace.dto.ai;

public record GeminiResult(

        String model,

        String generatedText,

        Integer inputTokens,

        Integer outputTokens,

        Integer totalTokens,

        long responseTime

) {
}