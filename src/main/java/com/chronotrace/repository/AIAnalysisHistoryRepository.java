package com.chronotrace.repository;

import com.chronotrace.entity.AIAnalysisHistory;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AIAnalysisHistoryRepository
        extends JpaRepository<AIAnalysisHistory, Long> {

    Optional<AIAnalysisHistory> findByAnalysisId(
            String analysisId
    );

    Optional<AIAnalysisHistory>
    findFirstByCacheKeyAndCacheValidTrueOrderByCreatedAtDesc(
            String cacheKey
    );

    List<AIAnalysisHistory>
    findTop50ByOrderByCreatedAtDesc();

    List<AIAnalysisHistory>
    findTop50ByBenchmarkIdOrderByCreatedAtDesc(
            String benchmarkId
    );

    long countBySource(String source);

    @Query("""
            SELECT COALESCE(SUM(a.inputTokens), 0)
            FROM AIAnalysisHistory a
            """)
    Long sumInputTokens();

    @Query("""
            SELECT COALESCE(SUM(a.outputTokens), 0)
            FROM AIAnalysisHistory a
            """)
    Long sumOutputTokens();

    @Query("""
            SELECT COALESCE(SUM(a.totalTokens), 0)
            FROM AIAnalysisHistory a
            """)
    Long sumTotalTokens();

    @Query("""
            SELECT COALESCE(SUM(a.cacheHits), 0)
            FROM AIAnalysisHistory a
            """)
    Long sumCacheHits();

    @Query("""
            SELECT COALESCE(
                SUM(a.totalTokens * a.cacheHits), 0
            )
            FROM AIAnalysisHistory a
            """)
    Long sumEstimatedTokensSaved();

    @Query("""
            SELECT AVG(a.aiResponseTime)
            FROM AIAnalysisHistory a
            WHERE a.source = 'LLM'
            """)
    Double averageAIResponseTime();

    @Modifying
    @Query("""
            UPDATE AIAnalysisHistory a
            SET a.cacheValid = false
            WHERE a.cacheKey = :cacheKey
              AND a.cacheValid = true
            """)
    int invalidateCacheKey(
            @Param("cacheKey") String cacheKey
    );
}