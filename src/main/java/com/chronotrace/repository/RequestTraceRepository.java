package com.chronotrace.repository;

import com.chronotrace.entity.RequestTrace;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RequestTraceRepository
        extends JpaRepository<RequestTrace, Long> {

    Optional<RequestTrace> findByTraceId(
            String traceId
    );
}