package com.chronotrace.dto;

public record MetricComparison(

        String metric,

        Double baselineValue,

        Double currentValue,

        Double absoluteChange,

        Double percentageChange,

        Double allowedMaximum,

        String status

) {
}