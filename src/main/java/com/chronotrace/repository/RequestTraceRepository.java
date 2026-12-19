package com.chronotrace.repository;

import com.chronotrace.entity.RequestTrace;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface RequestTraceRepository
        extends JpaRepository<RequestTrace, Long> {

    List<RequestTrace> findByTimestampBetweenOrderByTimestampDesc(
            Instant startTime,
            Instant endTime
    );
}