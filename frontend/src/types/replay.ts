export interface ReplayHistory {

    id: number;

    originalTraceId: string;
    replayTraceId: string | null;

    requestMethod: string;
    requestUri: string;

    originalStatus: number;
    replayStatus: number | null;

    originalExecutionTime: number;
    replayExecutionTime: number | null;
    clientExecutionTime: number | null;

    timeDifference: number | null;
    improvementPercentage: number | null;

    result: string;
    errorMessage: string | null;

    replayedAt: string;
}

export interface ReplayableTrace {

    id: number;
    traceId: string;

    requestMethod: string;
    requestUri: string;

    responseStatus: number;
    executionTime: number;

    timestamp: string;
    slowRequest: boolean;
    failed: boolean;
}