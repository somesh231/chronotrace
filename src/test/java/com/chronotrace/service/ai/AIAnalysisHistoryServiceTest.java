package com.chronotrace.service.ai;

import com.chronotrace.dto.ai.AIAnalysisResult;
import com.chronotrace.dto.ai.AIAnalysisHistoryResponse;
import com.chronotrace.dto.ai.AIUsageStats;

import com.chronotrace.entity.AIAnalysisHistory;
import com.chronotrace.repository.AIAnalysisHistoryRepository;
import com.chronotrace.fixture.AITestData;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.web.server.ResponseStatusException;

import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AIAnalysisHistoryServiceTest {

    private static final String CACHE_KEY =
            "a".repeat(64);

    @Mock
    private AIAnalysisHistoryRepository repository;

    private ObjectMapper objectMapper;

    private AIAnalysisHistoryService historyService;

    @BeforeEach
    void setUp() {

        objectMapper = new ObjectMapper();

        historyService = new AIAnalysisHistoryService(
                repository,
                objectMapper
        );
    }

    // Test 1: Save successful LLM report

    @Test
    void shouldSaveSuccessfulLLMAnalysis() {

        AIAnalysisResult result =
                AITestData.createAIAnalysisResult();

        historyService.saveAnalysis(
                AITestData.BASELINE_ID,
                AITestData.BENCHMARK_ID,
                CACHE_KEY,
                result
        );

        ArgumentCaptor<AIAnalysisHistory> captor =
                ArgumentCaptor.forClass(
                        AIAnalysisHistory.class
                );

        verify(repository).save(captor.capture());

        AIAnalysisHistory saved = captor.getValue();

        assertEquals(
                AITestData.ANALYSIS_ID,
                saved.getAnalysisId()
        );

        assertEquals("LLM", saved.getSource());

        assertEquals("COMPLETED", saved.getStatus());

        assertEquals(2270, saved.getTotalTokens());

        assertEquals(CACHE_KEY, saved.getCacheKey());

        assertTrue(saved.isCacheValid());

        assertEquals(0L, saved.getCacheHits());

        assertNotNull(saved.getResultJson());

        verify(repository).invalidateCacheKey(CACHE_KEY);
    }

    // Test 2: Verify JSON persistence

    @Test
    void shouldSerializeCompleteAnalysisResult() {

        AIAnalysisResult original =
                AITestData.createAIAnalysisResult();

        historyService.saveAnalysis(
                AITestData.BASELINE_ID,
                AITestData.BENCHMARK_ID,
                CACHE_KEY,
                original
        );

        ArgumentCaptor<AIAnalysisHistory> captor =
                ArgumentCaptor.forClass(
                        AIAnalysisHistory.class
                );

        verify(repository).save(captor.capture());

        AIAnalysisResult restored =
                objectMapper.readValue(
                        captor.getValue().getResultJson(),
                        AIAnalysisResult.class
                );

        assertEquals(
                original.analysisId(),
                restored.analysisId()
        );

        assertEquals(
                original.analysis(),
                restored.analysis()
        );

        assertEquals(
                original.rootCauseReport(),
                restored.rootCauseReport()
        );
    }

    // Test 3: Cache miss

    @Test
    void shouldReturnEmptyWhenCacheDoesNotExist() {

        when(repository
                .findFirstByCacheKeyAndCacheValidTrueOrderByCreatedAtDesc(
                        CACHE_KEY
                ))
                .thenReturn(Optional.empty());

        Optional<AIAnalysisResult> result =
                historyService.findCachedAnalysis(CACHE_KEY);

        assertTrue(result.isEmpty());
    }

    // Test 4: Cache hit

    @Test
    void shouldReturnCachedAnalysis() {

        AIAnalysisHistory history = createHistory();

        when(repository
                .findFirstByCacheKeyAndCacheValidTrueOrderByCreatedAtDesc(
                        CACHE_KEY
                ))
                .thenReturn(Optional.of(history));

        AIAnalysisResult result =
                historyService.findCachedAnalysis(CACHE_KEY)
                        .orElseThrow();

        assertEquals("CACHE", result.source());

        assertEquals("COMPLETED", result.status());

        assertEquals(
                AITestData.ANALYSIS_ID,
                result.analysisId()
        );

        assertEquals(
                AITestData.createAIResponse(),
                result.analysis()
        );
    }

    // Test 5: Cache hits consume no additional tokens

    @Test
    void shouldReturnZeroTokensForCachedAnalysis() {

        when(repository
                .findFirstByCacheKeyAndCacheValidTrueOrderByCreatedAtDesc(
                        CACHE_KEY
                ))
                .thenReturn(Optional.of(createHistory()));

        AIAnalysisResult result =
                historyService.findCachedAnalysis(CACHE_KEY)
                        .orElseThrow();

        assertEquals(0, result.inputTokens());

        assertEquals(0, result.outputTokens());

        assertEquals(0, result.totalTokens());

        assertNull(result.aiResponseTime());
    }

    // Test 6: Increment cache hit counter

    @Test
    void shouldIncrementCacheHitCount() {

        AIAnalysisHistory history = createHistory();

        history.setCacheHits(5L);

        when(repository
                .findFirstByCacheKeyAndCacheValidTrueOrderByCreatedAtDesc(
                        CACHE_KEY
                ))
                .thenReturn(Optional.of(history));

        historyService.findCachedAnalysis(CACHE_KEY);

        assertEquals(6L, history.getCacheHits());
    }

    // Test 7: Update last accessed time

    @Test
    void shouldUpdateLastAccessedTime() {

        AIAnalysisHistory history = createHistory();

        Instant previousAccess =
                Instant.parse("2026-12-20T10:00:00Z");

        history.setLastAccessedAt(previousAccess);

        when(repository
                .findFirstByCacheKeyAndCacheValidTrueOrderByCreatedAtDesc(
                        CACHE_KEY
                ))
                .thenReturn(Optional.of(history));

        historyService.findCachedAnalysis(CACHE_KEY);

        assertTrue(
                history.getLastAccessedAt()
                        .isAfter(previousAccess)
        );
    }

    // Test 8: Corrupted cache entry

    @Test
    void shouldInvalidateCorruptedCache() {

        AIAnalysisHistory history = createHistory();

        history.setResultJson("{invalid-json");

        when(repository
                .findFirstByCacheKeyAndCacheValidTrueOrderByCreatedAtDesc(
                        CACHE_KEY
                ))
                .thenReturn(Optional.of(history));

        Optional<AIAnalysisResult> result =
                historyService.findCachedAnalysis(CACHE_KEY);

        assertTrue(result.isEmpty());

        assertFalse(history.isCacheValid());
    }

    // Test 9: Fallback reports should not be cached

    @Test
    void shouldNotCacheFallbackAnalysis() {

        AIAnalysisResult original =
                AITestData.createAIAnalysisResult();

        AIAnalysisResult fallback =
                new AIAnalysisResult(
                        original.analysisId(),
                        "RULE_BASED",
                        "CHRONOTRACE",
                        original.model(),
                        "FALLBACK",
                        original.promptVersion(),
                        null,
                        null,
                        null,
                        null,
                        "RATE_LIMIT_EXCEEDED",
                        original.rootCauseReport(),
                        original.analysis(),
                        original.generatedAt()
                );

        historyService.saveAnalysis(
                AITestData.BASELINE_ID,
                AITestData.BENCHMARK_ID,
                CACHE_KEY,
                fallback
        );

        ArgumentCaptor<AIAnalysisHistory> captor =
                ArgumentCaptor.forClass(
                        AIAnalysisHistory.class
                );

        verify(repository).save(captor.capture());

        assertFalse(
                captor.getValue().isCacheValid()
        );

        assertEquals(
                "RULE_BASED",
                captor.getValue().getSource()
        );

        assertEquals(
                "RATE_LIMIT_EXCEEDED",
                captor.getValue().getFallbackReason()
        );

        verify(repository, never())
                .invalidateCacheKey(anyString());
    }

    // Test 10: Retrieve historical reports

    @Test
    void shouldReturnAnalysisHistory() {

        when(repository
                .findTop50ByOrderByCreatedAtDesc())
                .thenReturn(List.of(createHistory()));

        List<AIAnalysisHistoryResponse> result =
                historyService.getHistory();

        assertEquals(1, result.size());

        assertEquals(
                AITestData.ANALYSIS_ID,
                result.getFirst().analysisId()
        );

        assertEquals(
                AITestData.ENDPOINT,
                result.getFirst().endpoint()
        );
    }

    // Test 11: Filter history by benchmark

    @Test
    void shouldReturnHistoryForSpecificBenchmark() {

        when(repository
                .findTop50ByBenchmarkIdOrderByCreatedAtDesc(
                        AITestData.BENCHMARK_ID
                ))
                .thenReturn(List.of(createHistory()));

        List<AIAnalysisHistoryResponse> result =
                historyService.getHistoryByBenchmark(
                        AITestData.BENCHMARK_ID
                );

        assertEquals(1, result.size());

        assertEquals(
                AITestData.BENCHMARK_ID,
                result.getFirst().benchmarkId()
        );
    }

    // Test 12: Retrieve full report

    @Test
    void shouldReturnAnalysisById() {

        when(repository.findByAnalysisId(
                AITestData.ANALYSIS_ID
        )).thenReturn(Optional.of(createHistory()));

        AIAnalysisResult result =
                historyService.getAnalysis(
                        AITestData.ANALYSIS_ID
                );

        assertEquals(
                AITestData.ANALYSIS_ID,
                result.analysisId()
        );

        assertEquals("LLM", result.source());

        assertEquals(2270, result.totalTokens());
    }

    // Test 13: Missing historical report

    @Test
    void shouldThrowNotFoundForMissingAnalysis() {

        when(repository.findByAnalysisId("missing-id"))
                .thenReturn(Optional.empty());

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> historyService.getAnalysis(
                                "missing-id"
                        )
                );

        assertEquals(
                404,
                exception.getStatusCode().value()
        );
    }

    // Test 14: Manual cache invalidation

    @Test
    void shouldInvalidateCacheWithoutDeletingHistory() {

        when(repository.findByAnalysisId(
                AITestData.ANALYSIS_ID
        )).thenReturn(Optional.of(createHistory()));

        historyService.invalidateCache(
                AITestData.ANALYSIS_ID
        );

        verify(repository)
                .invalidateCacheKey(CACHE_KEY);

        verify(repository, never())
                .delete(any(AIAnalysisHistory.class));

        verify(repository, never())
                .deleteById(anyLong());
    }

    // Test 15: Calculate AI usage statistics

    @Test
    void shouldCalculateUsageStatistics() {

        when(repository.count())
                .thenReturn(3L);

        when(repository.countBySource("LLM"))
                .thenReturn(2L);

        when(repository.countBySource("RULE_BASED"))
                .thenReturn(1L);

        when(repository.sumCacheHits())
                .thenReturn(7L);

        when(repository.sumInputTokens())
                .thenReturn(3294L);

        when(repository.sumOutputTokens())
                .thenReturn(1246L);

        when(repository.sumTotalTokens())
                .thenReturn(4540L);

        when(repository.sumEstimatedTokensSaved())
                .thenReturn(15890L);

        when(repository.averageAIResponseTime())
                .thenReturn(4569.0);

        AIUsageStats stats =
                historyService.getUsageStats();

        assertEquals(3L, stats.totalAnalyses());

        assertEquals(2L, stats.llmAnalyses());

        assertEquals(1L, stats.fallbackAnalyses());

        assertEquals(7L, stats.cacheHits());

        assertEquals(4540L, stats.totalTokens());

        assertEquals(
                15890L,
                stats.estimatedTokensSaved()
        );

        assertEquals(
                70.0,
                stats.cacheHitRate(),
                0.001
        );

        assertEquals(
                4569.0,
                stats.averageAIResponseTime(),
                0.001
        );
    }

    // Test 16: Empty usage statistics

    @Test
    void shouldHandleEmptyUsageStatistics() {

        when(repository.count())
                .thenReturn(0L);

        when(repository.countBySource("LLM"))
                .thenReturn(0L);

        when(repository.countBySource("RULE_BASED"))
                .thenReturn(0L);

        when(repository.sumCacheHits())
                .thenReturn(0L);

        when(repository.sumInputTokens())
                .thenReturn(0L);

        when(repository.sumOutputTokens())
                .thenReturn(0L);

        when(repository.sumTotalTokens())
                .thenReturn(0L);

        when(repository.sumEstimatedTokensSaved())
                .thenReturn(0L);

        when(repository.averageAIResponseTime())
                .thenReturn(null);

        AIUsageStats stats =
                historyService.getUsageStats();

        assertEquals(0L, stats.totalAnalyses());

        assertEquals(0L, stats.cacheHits());

        assertEquals(0L, stats.totalTokens());

        assertEquals(
                0.0,
                stats.cacheHitRate(),
                0.001
        );

        assertNull(stats.averageAIResponseTime());
    }

    // Reusable database entity fixture

    private AIAnalysisHistory createHistory() {

        AIAnalysisResult result =
                AITestData.createAIAnalysisResult();

        return AIAnalysisHistory.builder()

                .analysisId(result.analysisId())

                .baselineId(AITestData.BASELINE_ID)

                .benchmarkId(AITestData.BENCHMARK_ID)

                .cacheKey(CACHE_KEY)

                .endpoint(AITestData.ENDPOINT)

                .source(result.source())

                .provider(result.provider())

                .model(result.model())

                .status(result.status())

                .promptVersion(result.promptVersion())

                .inputTokens(result.inputTokens())

                .outputTokens(result.outputTokens())

                .totalTokens(result.totalTokens())

                .aiResponseTime(result.aiResponseTime())

                .cacheHits(0L)

                .cacheValid(true)

                .resultJson(
                        objectMapper.writeValueAsString(result)
                )

                .createdAt(result.generatedAt())

                .lastAccessedAt(result.generatedAt())

                .build();
    }
}