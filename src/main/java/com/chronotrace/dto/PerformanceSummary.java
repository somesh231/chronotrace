package com.chronotrace.dto;

public interface PerformanceSummary {

    Long getTotalRequests();

    Double getAverageResponseTime();

    Long getMinResponseTime();

    Long getMaxResponseTime();

    Double getP50();

    Double getP95();

    Double getP99();

    Long getFailedRequests();

    Long getSlowRequests();

    Double getErrorRate();

    Double getSlowRequestRate();
}