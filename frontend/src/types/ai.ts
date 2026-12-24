export interface MethodRegression {
    className: string;
    methodName: string;
    baselineAverageCallsPerRequest: number;
    currentAverageCallsPerRequest: number;
    baselineAverageExclusiveTime: number;
    currentAverageExclusiveTime: number;
    additionalExecutionTime: number;
    percentageChange: number | null;
    regressionContributionPercentage: number | null;
    status: string;
    observation: string;
}

export interface MethodEvidence {
    className: string;
    methodName: string;
    invocationCount: number;
    totalInclusiveTime: number;
    totalExclusiveTime: number;
    averageInclusiveTime: number;
    averageExclusiveTime: number;
    maximumExecutionTime: number;
    failedInvocations: number;
    percentageOfRequestTime: number;
}

export interface BenchmarkEvidence {
    benchmarkId: string;
    endpoint: string;
    totalSamples: number;
    successfulSamples: number;
    analysedSamples: number;
    skippedSamples: number;
    evidenceCoveragePercentage: number;
    benchmarkAverageLatency: number | null;
    analysedAverageLatency: number | null;
    methods: MethodEvidence[];
    warnings: string[];
}

export interface RootCauseReport {
    analysisId: string;
    baselineId: string;
    baselineName: string;
    endpoint: string;
    regressionStatus: string;
    analysisStatus: string;
    evidenceQuality: string;

    baselineAverageLatency: number | null;
    currentAverageLatency: number | null;
    additionalRequestLatency: number | null;
    regressionPercentage: number | null;

    primaryCandidate: MethodRegression | null;
    methodRegressions: MethodRegression[];

    baselineEvidence: BenchmarkEvidence;
    currentEvidence: BenchmarkEvidence;

    findings: string[];
    recommendations: string[];
    analysedAt: string;
}

export interface AIRecommendation {
    priority: string;
    title: string;
    description: string;
    supportingEvidence: string;
    verificationStep: string;
    expectedBenefit: string;
}

export interface AIAnalysisResponse {
    summary: string;
    primarySuspect: string | null;
    confidence: string;
    observedFacts: string[];
    potentialCauses: string[];
    recommendations: AIRecommendation[];
    limitations: string[];
    verificationSteps: string[];
}

export interface AIAnalysisResult {
    analysisId: string;
    source: "LLM" | "CACHE" | "RULE_BASED";
    provider: string;
    model: string;
    status: string;
    promptVersion: string;

    inputTokens: number | null;
    outputTokens: number | null;
    totalTokens: number | null;
    aiResponseTime: number | null;

    fallbackReason: string | null;

    rootCauseReport: RootCauseReport;
    analysis: AIAnalysisResponse;
    generatedAt: string;
}

export interface AIAnalysisHistoryResponse {
    analysisId: string;
    baselineId: string;
    benchmarkId: string;
    endpoint: string;

    source: string;
    provider: string;
    model: string;
    status: string;
    promptVersion: string;

    inputTokens: number | null;
    outputTokens: number | null;
    totalTokens: number | null;
    aiResponseTime: number | null;

    cacheHits: number;
    cacheValid: boolean;
    fallbackReason: string | null;

    createdAt: string;
    lastAccessedAt: string | null;
}

export interface AIUsageStats {
    totalAnalyses: number;
    llmAnalyses: number;
    fallbackAnalyses: number;
    cacheHits: number;

    totalInputTokens: number;
    totalOutputTokens: number;
    totalTokens: number;
    estimatedTokensSaved: number;

    cacheHitRate: number;
    averageAIResponseTime: number | null;
}