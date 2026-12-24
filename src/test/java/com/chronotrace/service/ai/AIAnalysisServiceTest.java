package com.chronotrace.service.ai;

import com.chronotrace.config.GeminiConfig;

import com.chronotrace.dto.ai.AIAnalysisResponse;
import com.chronotrace.dto.ai.AIAnalysisResult;
import com.chronotrace.dto.ai.AIPrompt;
import com.chronotrace.dto.ai.GeminiResult;
import com.chronotrace.dto.ai.RootCauseReport;

import com.chronotrace.exception.AIProviderException;
import com.chronotrace.fixture.AITestData;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AIAnalysisServiceTest {

    @Mock
    private RootCauseAnalysisService rootCauseAnalysisService;

    @Mock
    private PromptBuilderService promptBuilderService;

    @Mock
    private GeminiClient geminiClient;

    @Mock
    private AIResponseValidator responseValidator;

    @Mock
    private GeminiConfig geminiConfig;

    @Mock
    private AICacheKeyGenerator cacheKeyGenerator;

    @Mock
    private AIAnalysisHistoryService historyService;

    @InjectMocks
    private AIAnalysisService aiAnalysisService;

    private RootCauseReport report;

    private AIPrompt prompt;

    private GeminiResult geminiResult;

    private AIAnalysisResponse aiResponse;

    private static final String CACHE_KEY =
            "test-cache-key";

    @BeforeEach
    void setUp() {

        report = AITestData.createRootCauseReport();

        aiResponse = AITestData.createAIResponse();

        prompt = new AIPrompt(
                AITestData.ANALYSIS_ID,
                "1.0.0",
                "System prompt",
                "User prompt",
                24,
                6
        );

        geminiResult =
                AITestData.createGeminiResult(
                        "{\"summary\":\"Regression detected\"}"
                );

        when(rootCauseAnalysisService.analyseRegression(
                AITestData.BASELINE_ID,
                AITestData.BENCHMARK_ID
        )).thenReturn(report);

        when(promptBuilderService.buildPrompt(report))
                .thenReturn(prompt);

        when(cacheKeyGenerator.generateKey(
                AITestData.BASELINE_ID,
                AITestData.BENCHMARK_ID,
                prompt
        )).thenReturn(CACHE_KEY);
    }

    private void mockCacheMiss() {

        when(historyService.findCachedAnalysis(CACHE_KEY))
                .thenReturn(Optional.empty());
    }

    private void mockSuccessfulGemini() {

        when(geminiClient.generateAnalysis(prompt))
                .thenReturn(geminiResult);

        when(responseValidator.validate(
                geminiResult.generatedText(),
                report
        )).thenReturn(aiResponse);
    }

    private void mockPersistence() {

        when(historyService.saveAnalysis(
                eq(AITestData.BASELINE_ID),
                eq(AITestData.BENCHMARK_ID),
                eq(CACHE_KEY),
                any(AIAnalysisResult.class)
        )).thenAnswer(
                invocation ->
                        invocation.getArgument(3)
        );
    }

    private void mockFallbackModel() {

        when(geminiConfig.getModel())
                .thenReturn("gemini-3.5-flash-lite");
    }

    // Test 1: Successful AI generation

    @Test
    void shouldGenerateSuccessfulAIAnalysis() {

        mockCacheMiss();

        mockSuccessfulGemini();

        mockPersistence();

        AIAnalysisResult result =
                aiAnalysisService.generateAnalysis(
                        AITestData.BASELINE_ID,
                        AITestData.BENCHMARK_ID
                );

        assertNotNull(result);

        assertEquals("LLM", result.source());

        assertEquals(
                "GOOGLE_GEMINI",
                result.provider()
        );

        assertEquals(
                "COMPLETED",
                result.status()
        );

        assertEquals(
                2270,
                result.totalTokens()
        );

        assertEquals(
                aiResponse,
                result.analysis()
        );

        assertNull(result.fallbackReason());

        verify(geminiClient)
                .generateAnalysis(prompt);

        verify(historyService).saveAnalysis(
                eq(AITestData.BASELINE_ID),
                eq(AITestData.BENCHMARK_ID),
                eq(CACHE_KEY),
                any(AIAnalysisResult.class)
        );
    }

    // Test 2: Cache hit

    @Test
    void shouldReturnCachedAnalysisWithoutCallingGemini() {

        AIAnalysisResult original =
                AITestData.createAIAnalysisResult();

        AIAnalysisResult cachedResult =
                new AIAnalysisResult(
                        original.analysisId(),
                        "CACHE",
                        original.provider(),
                        original.model(),
                        "COMPLETED",
                        original.promptVersion(),
                        0,
                        0,
                        0,
                        null,
                        null,
                        original.rootCauseReport(),
                        original.analysis(),
                        original.generatedAt()
                );

        when(historyService.findCachedAnalysis(CACHE_KEY))
                .thenReturn(Optional.of(cachedResult));

        AIAnalysisResult result =
                aiAnalysisService.generateAnalysis(
                        AITestData.BASELINE_ID,
                        AITestData.BENCHMARK_ID
                );

        assertEquals("CACHE", result.source());

        assertEquals(0, result.totalTokens());

        assertEquals(
                cachedResult.analysisId(),
                result.analysisId()
        );

        verifyNoInteractions(geminiClient);

        verifyNoInteractions(responseValidator);

        verify(historyService, never()).saveAnalysis(
                anyString(),
                anyString(),
                anyString(),
                any(AIAnalysisResult.class)
        );
    }

    // Test 3: Force refresh

    @Test
    void shouldBypassCacheWhenForceRefreshIsEnabled() {

        mockSuccessfulGemini();

        mockPersistence();

        AIAnalysisResult result =
                aiAnalysisService.generateAnalysis(
                        AITestData.BASELINE_ID,
                        AITestData.BENCHMARK_ID,
                        true
                );

        assertEquals("LLM", result.source());

        verify(historyService, never())
                .findCachedAnalysis(anyString());

        verify(geminiClient)
                .generateAnalysis(prompt);
    }

    // Test 4: Rate limit fallback

    @Test
    void shouldGenerateFallbackWhenRateLimitExceeded() {

        mockCacheMiss();

        mockPersistence();

        mockFallbackModel();

        when(geminiClient.generateAnalysis(prompt))
                .thenThrow(
                        new AIProviderException(
                                "RATE_LIMIT_EXCEEDED",
                                "Quota exceeded"
                        )
                );

        AIAnalysisResult result =
                aiAnalysisService.generateAnalysis(
                        AITestData.BASELINE_ID,
                        AITestData.BENCHMARK_ID
                );

        assertEquals(
                "RULE_BASED",
                result.source()
        );

        assertEquals(
                "CHRONOTRACE",
                result.provider()
        );

        assertEquals(
                "FALLBACK",
                result.status()
        );

        assertEquals(
                "RATE_LIMIT_EXCEEDED",
                result.fallbackReason()
        );

        assertNotNull(result.analysis());

        assertEquals(
                "LOW",
                result.analysis().confidence()
        );

        assertEquals(
                AITestData.PRIMARY_SUSPECT,
                result.analysis().primarySuspect()
        );

        verifyNoInteractions(responseValidator);
    }

    // Test 5: Disabled AI fallback

    @Test
    void shouldGenerateFallbackWhenAIIsDisabled() {

        mockCacheMiss();

        mockPersistence();

        mockFallbackModel();

        when(geminiClient.generateAnalysis(prompt))
                .thenThrow(
                        new AIProviderException(
                                "AI_DISABLED",
                                "Gemini is disabled"
                        )
                );

        AIAnalysisResult result =
                aiAnalysisService.generateAnalysis(
                        AITestData.BASELINE_ID,
                        AITestData.BENCHMARK_ID
                );

        assertEquals(
                "RULE_BASED",
                result.source()
        );

        assertEquals(
                "AI_DISABLED",
                result.fallbackReason()
        );

        assertNull(result.totalTokens());

        assertNotNull(result.rootCauseReport());

        assertFalse(
                result.analysis()
                        .recommendations()
                        .isEmpty()
        );
    }

    // Test 6: Response validation failure

    @Test
    void shouldGenerateFallbackWhenAIResponseIsInvalid() {

        mockCacheMiss();

        mockPersistence();

        mockFallbackModel();

        when(geminiClient.generateAnalysis(prompt))
                .thenReturn(geminiResult);

        when(responseValidator.validate(
                geminiResult.generatedText(),
                report
        )).thenThrow(
                new AIProviderException(
                        "UNSUPPORTED_AI_SUSPECT",
                        "Invalid regression candidate"
                )
        );

        AIAnalysisResult result =
                aiAnalysisService.generateAnalysis(
                        AITestData.BASELINE_ID,
                        AITestData.BENCHMARK_ID
                );

        assertEquals(
                "RULE_BASED",
                result.source()
        );

        assertEquals(
                "UNSUPPORTED_AI_SUSPECT",
                result.fallbackReason()
        );

        // Gemini already consumed tokens before validation failed.

        assertEquals(
                2270,
                result.totalTokens()
        );

        assertEquals(
                4569L,
                result.aiResponseTime()
        );

        assertEquals(
                AITestData.PRIMARY_SUSPECT,
                result.analysis().primarySuspect()
        );
    }

    // Test 7: Verify fallback persistence

    @Test
    void shouldPersistFallbackAnalysis() {

        mockCacheMiss();

        mockPersistence();

        mockFallbackModel();

        when(geminiClient.generateAnalysis(prompt))
                .thenThrow(
                        new AIProviderException(
                                "NETWORK_ERROR",
                                "Connection failed"
                        )
                );

        AIAnalysisResult result =
                aiAnalysisService.generateAnalysis(
                        AITestData.BASELINE_ID,
                        AITestData.BENCHMARK_ID
                );

        verify(historyService).saveAnalysis(
                AITestData.BASELINE_ID,
                AITestData.BENCHMARK_ID,
                CACHE_KEY,
                result
        );

        assertEquals(
                "FALLBACK",
                result.status()
        );

        assertEquals(
                "NETWORK_ERROR",
                result.fallbackReason()
        );
    }
}