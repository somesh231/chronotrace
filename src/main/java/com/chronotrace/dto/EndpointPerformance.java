package com.chronotrace.dto;

public interface EndpointPerformance {

    String getRequestUri();

    String getRequestMethod();

    Long getTotalRequests();

    Double getAverageResponseTime();

    Long getMaxResponseTime();

    Double getP95();

    Long getFailedRequests();

    Long getSlowRequests();

    Double getErrorRate();
}