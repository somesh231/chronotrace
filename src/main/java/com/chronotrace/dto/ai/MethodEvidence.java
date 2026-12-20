package com.chronotrace.dto.ai;

public record MethodEvidence(

        String className,

        String methodName,

        int invocationCount,

        long totalInclusiveTime,

        long totalExclusiveTime,

        double averageInclusiveTime,

        double averageExclusiveTime,

        long maximumExecutionTime,

        int failedInvocations,

        double percentageOfRequestTime

) {
}