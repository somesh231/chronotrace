package com.chronotrace.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(
        name = "ai_analysis_history",
        indexes = {
                @Index(
                        name = "idx_ai_cache_key",
                        columnList = "cache_key"
                ),
                @Index(
                        name = "idx_ai_benchmark_id",
                        columnList = "benchmark_id"
                ),
                @Index(
                        name = "idx_ai_created_at",
                        columnList = "created_at"
                )
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AIAnalysisHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String analysisId;

    @Column(name = "baseline_id", nullable = false)
    private String baselineId;

    @Column(name = "benchmark_id", nullable = false)
    private String benchmarkId;

    @Column(name = "cache_key", nullable = false, length = 64)
    private String cacheKey;

    private String endpoint;

    private String source;

    private String provider;

    private String model;

    private String status;

    private String promptVersion;

    private Integer inputTokens;

    private Integer outputTokens;

    private Integer totalTokens;

    private Long aiResponseTime;

    @Builder.Default
    private long cacheHits = 0;

    @Builder.Default
    private boolean cacheValid = false;

    private String fallbackReason;

    @Column(
            nullable = false,
            columnDefinition = "TEXT"
    )
    private String resultJson;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    private Instant lastAccessedAt;
}