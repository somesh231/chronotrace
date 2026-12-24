package com.chronotrace.service.ai;

import com.chronotrace.config.GeminiConfig;
import com.chronotrace.dto.ai.AIPrompt;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

import java.util.HexFormat;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AICacheKeyGenerator {

    private final GeminiConfig geminiConfig;

    private final ObjectMapper objectMapper;

    private static final String CACHE_VERSION = "1";


    public String generateKey(

            String baselineId,

            String benchmarkId,

            AIPrompt prompt

    ) {

        String cacheInput = objectMapper.writeValueAsString(

                List.of(

                        CACHE_VERSION,

                        "GOOGLE_GEMINI",

                        baselineId,

                        benchmarkId,

                        geminiConfig.getModel(),

                        geminiConfig.getTemperature(),

                        geminiConfig.getMaxOutputTokens(),

                        prompt.promptVersion(),

                        prompt.systemPrompt(),

                        prompt.userPrompt()

                )

        );

        return generateHash(cacheInput);
    }


    private String generateHash(String input) {

        try {

            MessageDigest digest =

                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(

                    input.getBytes(StandardCharsets.UTF_8)

            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException exception) {

            throw new IllegalStateException(

                    "Unable to generate AI cache key.",

                    exception

            );
        }
    }
}