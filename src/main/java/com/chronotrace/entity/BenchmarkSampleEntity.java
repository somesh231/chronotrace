package com.chronotrace.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
        name = "benchmark_samples",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_benchmark_iteration",
                        columnNames = {
                                "benchmark_run_id",
                                "iteration"
                        }
                )
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BenchmarkSampleEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "benchmark_run_id",
            nullable = false
    )
    private BenchmarkRun benchmarkRun;

    @Column(nullable = false)
    private int iteration;

    private Long executionTime;

    private Integer responseStatus;

    private boolean successful;

    private String traceId;

    @Column(length = 1000)
    private String errorMessage;
}