package com.chronotrace.repository;

import com.chronotrace.entity.BenchmarkRun;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BenchmarkRunRepository
        extends JpaRepository<BenchmarkRun, Long> {

    Optional<BenchmarkRun> findByBenchmarkId(
            String benchmarkId
    );

    List<BenchmarkRun>
    findTop50ByOrderByStartedAtDesc();

    List<BenchmarkRun>
    findTop50ByEndpointOrderByStartedAtDesc(
            String endpoint
    );
}