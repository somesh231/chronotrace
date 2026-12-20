package com.chronotrace.dto.ai;

public record AIPrompt(

        String analysisId,

        String promptVersion,

        String systemPrompt,

        String userPrompt,

        int inputCharacters,

        int estimatedInputTokens

) {
}