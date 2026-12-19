export interface PerformanceSummary {
    totalRequests: number;
    averageResponseTime: number;
    minResponseTime: number;
    maxResponseTime: number;
    p50: number;
    p95: number;
    p99: number;
    failedRequests: number;
    slowRequests: number;
    errorRate: number;
    slowRequestRate: number;
}

export interface PerformanceTrend {
    timeBucket: string;
    totalRequests: number;
    averageResponseTime: number;
    p95: number;
    failedRequests: number;
}

export interface EndpointPerformance {
    requestUri: string;
    requestMethod: string;
    totalRequests: number;
    averageResponseTime: number;
    maxResponseTime: number;
    p95: number;
    failedRequests: number;
    slowRequests: number;
    errorRate: number;
}

export interface MethodBottleneck {
    className: string;
    methodName: string;
    invocationCount: number;
    averageExecutionTime: number;
    maxExecutionTime: number;
    averageExclusiveTime: number;
    totalExclusiveTime: number;
    failedInvocations: number;
}

export interface QueueStats {
    queueSize: number;
    queueCapacity: number;
    remainingCapacity: number;
    batchSize: number;
    submittedEvents: number;
    processedEvents: number;
    droppedEvents: number;
    failedEvents: number;
    running: boolean;
}