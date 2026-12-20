package com.chronotrace.repository;

import com.chronotrace.entity.BenchmarkBaseline;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BenchmarkBaselineRepository
        extends JpaRepository<BenchmarkBaseline, Long> {

    Optional<BenchmarkBaseline> findByBaselineId(
            String baselineId
    );

    List<BenchmarkBaseline>
    findTop100ByOrderByCreatedAtDesc();
}