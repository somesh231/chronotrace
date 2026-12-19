package com.chronotrace.repository;

import com.chronotrace.entity.MethodTrace;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MethodTraceRepository
        extends JpaRepository<MethodTrace, Long> {

    List<MethodTrace> findByTraceIdOrderByStartTimeAsc(
            String traceId
    );
}