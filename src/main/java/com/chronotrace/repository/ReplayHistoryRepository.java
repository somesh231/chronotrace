package com.chronotrace.repository;

import com.chronotrace.entity.ReplayHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReplayHistoryRepository
        extends JpaRepository<ReplayHistory, Long> {

    List<ReplayHistory> findTop100ByOrderByReplayedAtDesc();

    List<ReplayHistory>
    findTop100ByOriginalTraceIdOrderByReplayedAtDesc(
            String originalTraceId
    );
}