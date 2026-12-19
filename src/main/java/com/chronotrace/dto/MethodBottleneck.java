package com.chronotrace.dto;

public interface MethodBottleneck {

    String getClassName();

    String getMethodName();

    Long getInvocationCount();

    Double getAverageExecutionTime();

    Long getMaxExecutionTime();

    Double getAverageExclusiveTime();

    Long getTotalExclusiveTime();

    Long getFailedInvocations();
}