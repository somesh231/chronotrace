export interface RequestTrace {
    id: number;
    traceId: string;
    requestMethod: string;
    requestUri: string;
    responseStatus: number;
    executionTime: number;
    timestamp: string;
    slowRequest: boolean;
    failed: boolean;
    errorMessage: string | null;
}

export interface MethodTrace {
    id: number;
    traceId: string;
    spanId: string | null;
    parentSpanId: string | null;
    className: string;
    methodName: string;
    executionTime: number;
    startTime: string;
    endTime: string;
    depth: number | null;
    failed: boolean;
    errorMessage: string | null;
}

export interface TraceTreeNode {
    traceId: string;
    spanId: string;
    parentSpanId: string | null;
    className: string;
    methodName: string;
    executionTime: number;
    startTime: string;
    endTime: string;
    depth: number;
    failed: boolean;
    errorMessage: string | null;
    children: TraceTreeNode[];
}