package com.chronotrace.dto;

import java.time.Instant;

public interface PerformanceTrend {

    Instant getTimeBucket();

    Long getTotalRequests();

    Double getAverageResponseTime();

    Double getP95();

    Long getFailedRequests();
}