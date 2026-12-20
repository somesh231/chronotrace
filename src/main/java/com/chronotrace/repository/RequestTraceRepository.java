package com.chronotrace.repository;

import com.chronotrace.entity.RequestTrace;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface RequestTraceRepository
        extends JpaRepository<RequestTrace, Long> {

    Optional<RequestTrace> findByTraceId(
            String traceId
    );

    List<RequestTrace> findByTimestampBetweenOrderByTimestampDesc(

            Instant startTime,

            Instant endTime

    );
}