package com.chronotrace.repository;

import com.chronotrace.dto.PerformanceSummary;
import com.chronotrace.dto.EndpointPerformance;
import com.chronotrace.dto.MethodBottleneck;
import com.chronotrace.dto.PerformanceTrend;

import com.chronotrace.entity.RequestTrace;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface AnalyticsRepository
        extends Repository<RequestTrace, Long> {

    @Query(value = """
        SELECT
            COUNT(*) AS "totalRequests",

            COALESCE(AVG(execution_time), 0)
                AS "averageResponseTime",

            COALESCE(MIN(execution_time), 0)
                AS "minResponseTime",

            COALESCE(MAX(execution_time), 0)
                AS "maxResponseTime",

            COALESCE(
                PERCENTILE_CONT(0.50)
                WITHIN GROUP (ORDER BY execution_time),
                0
            ) AS "p50",

            COALESCE(
                PERCENTILE_CONT(0.95)
                WITHIN GROUP (ORDER BY execution_time),
                0
            ) AS "p95",

            COALESCE(
                PERCENTILE_CONT(0.99)
                WITHIN GROUP (ORDER BY execution_time),
                0
            ) AS "p99",

            COUNT(*) FILTER (WHERE failed = true)
                AS "failedRequests",

            COUNT(*) FILTER (WHERE slow_request = true)
                AS "slowRequests",

            COALESCE(
                100.0 * COUNT(*) FILTER (WHERE failed = true)
                / NULLIF(COUNT(*), 0),
                0
            ) AS "errorRate",

            COALESCE(
                100.0 * COUNT(*) FILTER (WHERE slow_request = true)
                / NULLIF(COUNT(*), 0),
                0
            ) AS "slowRequestRate"

        FROM request_traces

        WHERE timestamp >= :since

        """, nativeQuery = true)
    PerformanceSummary getPerformanceSummary(
            @Param("since") Instant since
    );


    @Query(value = """
        SELECT
            request_uri AS "requestUri",

            request_method AS "requestMethod",

            COUNT(*) AS "totalRequests",

            AVG(execution_time)
                AS "averageResponseTime",

            MAX(execution_time)
                AS "maxResponseTime",

            PERCENTILE_CONT(0.95)
                WITHIN GROUP (ORDER BY execution_time)
                AS "p95",

            COUNT(*) FILTER (WHERE failed = true)
                AS "failedRequests",

            COUNT(*) FILTER (WHERE slow_request = true)
                AS "slowRequests",

            100.0 * COUNT(*) FILTER (WHERE failed = true)
                / COUNT(*) AS "errorRate"

        FROM request_traces

        WHERE timestamp >= :since

        GROUP BY request_uri, request_method

        ORDER BY AVG(execution_time) DESC

        """, nativeQuery = true)
    List<EndpointPerformance> getEndpointPerformance(
            @Param("since") Instant since
    );


    @Query(value = """
        WITH child_times AS (

            SELECT
                trace_id,
                parent_span_id,
                SUM(execution_time) AS child_time

            FROM method_traces

            WHERE parent_span_id IS NOT NULL

            GROUP BY trace_id, parent_span_id
        ),

        method_stats AS (

            SELECT
                m.class_name,
                m.method_name,
                m.execution_time,
                m.failed,

                GREATEST(
                    m.execution_time
                    - COALESCE(c.child_time, 0),
                    0
                ) AS exclusive_time

            FROM method_traces m

            LEFT JOIN child_times c
                ON m.span_id = c.parent_span_id
                AND m.trace_id = c.trace_id

            WHERE m.start_time >= :since
                AND m.span_id IS NOT NULL
        )

        SELECT
            class_name AS "className",

            method_name AS "methodName",

            COUNT(*) AS "invocationCount",

            AVG(execution_time)
                AS "averageExecutionTime",

            MAX(execution_time)
                AS "maxExecutionTime",

            AVG(exclusive_time)
                AS "averageExclusiveTime",

            CAST(SUM(exclusive_time) AS BIGINT)
                AS "totalExclusiveTime",

            COUNT(*) FILTER (WHERE failed = true)
                AS "failedInvocations"

        FROM method_stats

        GROUP BY class_name, method_name

        ORDER BY AVG(exclusive_time) DESC

        LIMIT 20

        """, nativeQuery = true)
    List<MethodBottleneck> getMethodBottlenecks(
            @Param("since") Instant since
    );


    @Query(value = """
        SELECT
            DATE_TRUNC('minute', timestamp)
                AS "timeBucket",

            COUNT(*) AS "totalRequests",

            AVG(execution_time)
                AS "averageResponseTime",

            PERCENTILE_CONT(0.95)
                WITHIN GROUP (ORDER BY execution_time)
                AS "p95",

            COUNT(*) FILTER (WHERE failed = true)
                AS "failedRequests"

        FROM request_traces

        WHERE timestamp >= :since

        GROUP BY DATE_TRUNC('minute', timestamp)

        ORDER BY DATE_TRUNC('minute', timestamp)

        """, nativeQuery = true)
    List<PerformanceTrend> getPerformanceTrend(
            @Param("since") Instant since
    );
}