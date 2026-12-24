package com.chronotrace.service.ai;

import com.chronotrace.config.GeminiConfig;
import com.chronotrace.dto.ai.AIPrompt;
import com.chronotrace.fixture.AITestData;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AICacheKeyGeneratorTest {

    @Mock
    private GeminiConfig geminiConfig;

    private AICacheKeyGenerator generator;

    private AIPrompt prompt;

    @BeforeEach
    void setUp() {

        when(geminiConfig.getModel())
                .thenReturn("gemini-3.5-flash-lite");

        when(geminiConfig.getTemperature())
                .thenReturn(0.2);

        when(geminiConfig.getMaxOutputTokens())
                .thenReturn(4096);

        generator = new AICacheKeyGenerator(
                geminiConfig,
                new ObjectMapper()
        );

        prompt = new AIPrompt(
                AITestData.ANALYSIS_ID,
                "1.0.0",
                "Analyse performance evidence.",
                "Request latency increased.",
                54,
                14
        );
    }

    // Test 1: Deterministic cache key

    @Test
    void shouldGenerateSameKeyForSameInputs() {

        String first = generateKey(prompt);

        String second = generateKey(prompt);

        assertEquals(first, second);
    }

    // Test 2: SHA-256 format

    @Test
    void shouldGenerateValidSha256Key() {

        String key = generateKey(prompt);

        assertNotNull(key);

        assertEquals(64, key.length());

        assertTrue(key.matches("[a-f0-9]{64}"));
    }

    // Test 3: Different baseline

    @Test
    void shouldChangeKeyWhenBaselineChanges() {

        String original = generateKey(prompt);

        String changed = generator.generateKey(
                "different-baseline",
                AITestData.BENCHMARK_ID,
                prompt
        );

        assertNotEquals(original, changed);
    }

    // Test 4: Different benchmark

    @Test
    void shouldChangeKeyWhenBenchmarkChanges() {

        String original = generateKey(prompt);

        String changed = generator.generateKey(
                AITestData.BASELINE_ID,
                "different-benchmark",
                prompt
        );

        assertNotEquals(original, changed);
    }

    // Test 5: Different model

    @Test
    void shouldChangeKeyWhenModelChanges() {

        String original = generateKey(prompt);

        when(geminiConfig.getModel())
                .thenReturn("different-model");

        String changed = generateKey(prompt);

        assertNotEquals(original, changed);
    }

    // Test 6: Different temperature

    @Test
    void shouldChangeKeyWhenTemperatureChanges() {

        String original = generateKey(prompt);

        when(geminiConfig.getTemperature())
                .thenReturn(0.5);

        String changed = generateKey(prompt);

        assertNotEquals(original, changed);
    }

    // Test 7: Different token limit

    @Test
    void shouldChangeKeyWhenTokenLimitChanges() {

        String original = generateKey(prompt);

        when(geminiConfig.getMaxOutputTokens())
                .thenReturn(8192);

        String changed = generateKey(prompt);

        assertNotEquals(original, changed);
    }

    // Test 8: Different prompt version

    @Test
    void shouldChangeKeyWhenPromptVersionChanges() {

        AIPrompt modifiedPrompt = new AIPrompt(
                prompt.analysisId(),
                "2.0.0",
                prompt.systemPrompt(),
                prompt.userPrompt(),
                prompt.inputCharacters(),
                prompt.estimatedInputTokens()
        );

        assertNotEquals(
                generateKey(prompt),
                generateKey(modifiedPrompt)
        );
    }

    // Test 9: Different system prompt

    @Test
    void shouldChangeKeyWhenSystemPromptChanges() {

        AIPrompt modifiedPrompt = new AIPrompt(
                prompt.analysisId(),
                prompt.promptVersion(),
                "New system instructions.",
                prompt.userPrompt(),
                0,
                0
        );

        assertNotEquals(
                generateKey(prompt),
                generateKey(modifiedPrompt)
        );
    }

    // Test 10: Different user prompt

    @Test
    void shouldChangeKeyWhenUserPromptChanges() {

        AIPrompt modifiedPrompt = new AIPrompt(
                prompt.analysisId(),
                prompt.promptVersion(),
                prompt.systemPrompt(),
                "New performance evidence.",
                0,
                0
        );

        assertNotEquals(
                generateKey(prompt),
                generateKey(modifiedPrompt)
        );
    }

    // Test 11: Random analysis ID should not affect cache

    @Test
    void shouldIgnoreAnalysisIdWhenGeneratingKey() {

        AIPrompt modifiedPrompt = new AIPrompt(
                "different-analysis-id",
                prompt.promptVersion(),
                prompt.systemPrompt(),
                prompt.userPrompt(),
                prompt.inputCharacters(),
                prompt.estimatedInputTokens()
        );

        assertEquals(
                generateKey(prompt),
                generateKey(modifiedPrompt)
        );
    }

    // Test 12: API key should not be accessed

    @Test
    void shouldNotAccessApiKeyDuringCacheGeneration() {

        generateKey(prompt);

        verify(geminiConfig, never()).getApiKey();
    }

    private String generateKey(AIPrompt inputPrompt) {

        return generator.generateKey(
                AITestData.BASELINE_ID,
                AITestData.BENCHMARK_ID,
                inputPrompt
        );
    }
}