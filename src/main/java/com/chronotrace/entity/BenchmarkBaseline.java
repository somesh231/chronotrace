package com.chronotrace.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "benchmark_baselines")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BenchmarkBaseline {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String baselineId;

    @Column(nullable = false)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "benchmark_run_id",
            nullable = false
    )
    private BenchmarkRun benchmarkRun;

    @Column(nullable = false)
    private double regressionThreshold;

    @Column(nullable = false)
    private Instant createdAt;
}