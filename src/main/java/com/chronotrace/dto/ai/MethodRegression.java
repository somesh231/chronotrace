package com.chronotrace.dto.ai;

public record MethodRegression(

        String className,

        String methodName,

        double baselineAverageCallsPerRequest,

        double currentAverageCallsPerRequest,

        double baselineAverageExclusiveTime,

        double currentAverageExclusiveTime,

        double additionalExecutionTime,

        Double percentageChange,

        Double regressionContributionPercentage,

        String status,

        String observation

) {
}