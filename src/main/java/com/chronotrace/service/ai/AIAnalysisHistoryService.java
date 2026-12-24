package com.chronotrace.service.ai;

import com.chronotrace.dto.ai.AIAnalysisHistoryResponse;
import com.chronotrace.dto.ai.AIAnalysisResult;
import com.chronotrace.dto.ai.AIUsageStats;

import com.chronotrace.entity.AIAnalysisHistory;

import com.chronotrace.repository.AIAnalysisHistoryRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AIAnalysisHistoryService {

    private final AIAnalysisHistoryRepository repository;

    private final ObjectMapper objectMapper;


    @Transactional
    public AIAnalysisResult saveAnalysis(

            String baselineId,

            String benchmarkId,

            String cacheKey,

            AIAnalysisResult result

    ) {

        boolean cacheable =

                "LLM".equals(result.source())

                        && "COMPLETED".equals(result.status());


        // Invalidate older cached versions only when
        // a successful replacement is available.

        if (cacheable) {

            repository.invalidateCacheKey(cacheKey);
        }


        String resultJson =

                objectMapper.writeValueAsString(result);


        AIAnalysisHistory history =

                AIAnalysisHistory.builder()

                        .analysisId(result.analysisId())

                        .baselineId(baselineId)

                        .benchmarkId(benchmarkId)

                        .cacheKey(cacheKey)

                        .endpoint(
                                result.rootCauseReport().endpoint()
                        )

                        .source(result.source())

                        .provider(result.provider())

                        .model(result.model())

                        .status(result.status())

                        .promptVersion(result.promptVersion())

                        .inputTokens(result.inputTokens())

                        .outputTokens(result.outputTokens())

                        .totalTokens(result.totalTokens())

                        .aiResponseTime(result.aiResponseTime())

                        .cacheHits(0)

                        .cacheValid(cacheable)

                        .fallbackReason(result.fallbackReason())

                        .resultJson(resultJson)

                        .createdAt(result.generatedAt())

                        .lastAccessedAt(Instant.now())

                        .build();


        repository.save(history);

        return result;
    }


    @Transactional
    public Optional<AIAnalysisResult> findCachedAnalysis(

            String cacheKey

    ) {

        Optional<AIAnalysisHistory> cachedHistory =

                repository
                        .findFirstByCacheKeyAndCacheValidTrueOrderByCreatedAtDesc(
                                cacheKey
                        );


        if (cachedHistory.isEmpty()) {

            return Optional.empty();
        }


        AIAnalysisHistory history = cachedHistory.get();


        AIAnalysisResult originalResult;

        try {

            originalResult = objectMapper.readValue(

                    history.getResultJson(),

                    AIAnalysisResult.class

            );

        } catch (RuntimeException exception) {

            // A corrupted or incompatible report
            // should not remain eligible for caching.

            history.setCacheValid(false);

            return Optional.empty();
        }


        if (originalResult == null

                || originalResult.analysis() == null

                || !"LLM".equals(originalResult.source())

                || !"COMPLETED".equals(originalResult.status())) {

            history.setCacheValid(false);

            return Optional.empty();
        }


        history.setCacheHits(

                history.getCacheHits() + 1

        );

        history.setLastAccessedAt(Instant.now());


        // The entity is managed by Hibernate.
        // Changes are saved through dirty checking.


        AIAnalysisResult cachedResult =

                new AIAnalysisResult(

                        originalResult.analysisId(),

                        "CACHE",

                        originalResult.provider(),

                        originalResult.model(),

                        "COMPLETED",

                        originalResult.promptVersion(),

                        0,

                        0,

                        0,

                        null,

                        null,

                        originalResult.rootCauseReport(),

                        originalResult.analysis(),

                        originalResult.generatedAt()

                );


        return Optional.of(cachedResult);
    }


    @Transactional(readOnly = true)
    public List<AIAnalysisHistoryResponse> getHistory() {

        return repository

                .findTop50ByOrderByCreatedAtDesc()

                .stream()

                .map(this::convertToHistoryResponse)

                .toList();
    }


    @Transactional(readOnly = true)
    public List<AIAnalysisHistoryResponse> getHistoryByBenchmark(

            String benchmarkId

    ) {

        return repository

                .findTop50ByBenchmarkIdOrderByCreatedAtDesc(
                        benchmarkId
                )

                .stream()

                .map(this::convertToHistoryResponse)

                .toList();
    }


    @Transactional(readOnly = true)
    public AIAnalysisResult getAnalysis(String analysisId) {

        AIAnalysisHistory history = findHistory(analysisId);

        try {

            return objectMapper.readValue(

                    history.getResultJson(),

                    AIAnalysisResult.class

            );

        } catch (RuntimeException exception) {

            throw new ResponseStatusException(

                    HttpStatus.INTERNAL_SERVER_ERROR,

                    "Stored AI report cannot be read."

            );
        }
    }


    @Transactional
    public void invalidateCache(String analysisId) {

        AIAnalysisHistory history = findHistory(analysisId);

        repository.invalidateCacheKey(

                history.getCacheKey()

        );
    }


    @Transactional(readOnly = true)
    public AIUsageStats getUsageStats() {

        long totalAnalyses = repository.count();

        long llmAnalyses =

                repository.countBySource("LLM");

        long fallbackAnalyses =

                repository.countBySource("RULE_BASED");

        long cacheHits = repository.sumCacheHits();

        long totalRequests = totalAnalyses + cacheHits;


        double cacheHitRate = totalRequests == 0

                ? 0.0

                : (cacheHits * 100.0) / totalRequests;


        cacheHitRate =

                Math.round(cacheHitRate * 100.0) / 100.0;


        return new AIUsageStats(

                totalAnalyses,

                llmAnalyses,

                fallbackAnalyses,

                cacheHits,

                repository.sumInputTokens(),

                repository.sumOutputTokens(),

                repository.sumTotalTokens(),

                repository.sumEstimatedTokensSaved(),

                cacheHitRate,

                repository.averageAIResponseTime()

        );
    }


    private AIAnalysisHistory findHistory(String analysisId) {

        return repository

                .findByAnalysisId(analysisId)

                .orElseThrow(() ->

                        new ResponseStatusException(

                                HttpStatus.NOT_FOUND,

                                "AI analysis report not found."

                        )

                );
    }


    private AIAnalysisHistoryResponse convertToHistoryResponse(

            AIAnalysisHistory history

    ) {

        return new AIAnalysisHistoryResponse(

                history.getAnalysisId(),

                history.getBaselineId(),

                history.getBenchmarkId(),

                history.getEndpoint(),

                history.getSource(),

                history.getProvider(),

                history.getModel(),

                history.getStatus(),

                history.getPromptVersion(),

                history.getInputTokens(),

                history.getOutputTokens(),

                history.getTotalTokens(),

                history.getAiResponseTime(),

                history.getCacheHits(),

                history.isCacheValid(),

                history.getFallbackReason(),

                history.getCreatedAt(),

                history.getLastAccessedAt()

        );
    }
}