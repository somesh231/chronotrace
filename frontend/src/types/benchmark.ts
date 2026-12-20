export interface BenchmarkRequest {
    endpoint: string;
    iterations: number;
    warmupRuns: number;
}

export interface BenchmarkSample {
    iteration: number;
    executionTime: number | null;
    responseStatus: number | null;
    successful: boolean;
    traceId: string | null;
    errorMessage: string | null;
}

export interface BenchmarkStatistics {
    totalRequests: number;
    successfulRequests: number;
    failedRequests: number;
    measuredRequests: number;
    successRate: number;
    errorRate: number;
    average: number | null;
    minimum: number | null;
    maximum: number | null;
    p50: number | null;
    p95: number | null;
    p99: number | null;
    standardDeviation: number | null;
}

export interface BenchmarkResponse {
    benchmarkId: string;
    endpoint: string;
    requestMethod: string;
    iterations: number;
    warmupRuns: number;
    warmupFailures: number;
    startedAt: string;
    completedAt: string;
    totalExecutionTime: number;
    status: string;
    statistics: BenchmarkStatistics;
    samples: BenchmarkSample[];
}

export interface CreateBaselineRequest {
    name: string;
    benchmarkId: string;
    regressionThreshold: number;
}

export interface BaselineResponse {
    baselineId: string;
    name: string;
    benchmarkId: string;
    endpoint: string;
    requestMethod: string;
    regressionThreshold: number;
    averageLatency: number | null;
    p95: number | null;
    p99: number | null;
    createdAt: string;
}

export interface MetricComparison {
    metric: string;
    baselineValue: number | null;
    currentValue: number | null;
    absoluteChange: number | null;
    percentageChange: number | null;
    allowedMaximum: number | null;
    status: string;
}

export interface RegressionReport {
    baselineId: string;
    baselineName: string;
    baselineBenchmarkId: string;
    currentBenchmarkId: string;
    endpoint: string;
    regressionThreshold: number;
    status: string;
    summary: string;
    metrics: MetricComparison[];
    violations: string[];
    comparedAt: string;
}