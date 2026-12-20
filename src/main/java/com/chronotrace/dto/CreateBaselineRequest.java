package com.chronotrace.dto;

public record CreateBaselineRequest(

        String name,

        String benchmarkId,

        double regressionThreshold

) {
}