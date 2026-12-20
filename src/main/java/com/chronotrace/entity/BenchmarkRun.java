package com.chronotrace.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "benchmark_runs",
        indexes = {
                @Index(
                        name = "idx_benchmark_endpoint",
                        columnList = "endpoint"
                ),
                @Index(
                        name = "idx_benchmark_started_at",
                        columnList = "started_at"
                )
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BenchmarkRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String benchmarkId;

    @Column(nullable = false)
    private String endpoint;

    private String requestMethod;

    private int iterations;

    private int warmupRuns;

    private int warmupFailures;

    @Column(name = "started_at")
    private Instant startedAt;

    private Instant completedAt;

    private long totalExecutionTime;

    private String status;

    // Statistical metrics

    private int totalRequests;

    private int successfulRequests;

    private int failedRequests;

    private int measuredRequests;

    private double successRate;

    private double errorRate;

    private Double averageLatency;

    private Long minimumLatency;

    private Long maximumLatency;

    private Double p50;

    private Double p95;

    private Double p99;

    private Double standardDeviation;

    @Builder.Default
    @OneToMany(
            mappedBy = "benchmarkRun",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @OrderBy("iteration ASC")
    private List<BenchmarkSampleEntity> samples =
            new ArrayList<>();

    public void addSample(BenchmarkSampleEntity sample) {

        samples.add(sample);

        sample.setBenchmarkRun(this);
    }
}