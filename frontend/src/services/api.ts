import axios from 'axios';

import type {
    PerformanceSummary,
    PerformanceTrend,
    EndpointPerformance,
    MethodBottleneck,
    QueueStats
} from '../types/analytics';

import type {
    RequestTrace,
    MethodTrace,
    TraceTreeNode
} from '../types/trace';

const api = axios.create({
    baseURL: '/api',
    timeout: 15000,
    headers: {
        Accept: 'application/json'
    }
});

export const getPerformanceSummary = async (
    hours: number = 24,
    signal?: AbortSignal
): Promise<PerformanceSummary> => {

    const response = await api.get<PerformanceSummary>(
        '/analytics/summary',
        { params: { hours }, signal }
    );

    return response.data;
};

export const getPerformanceTrend = async (
    hours: number = 24,
    signal?: AbortSignal
): Promise<PerformanceTrend[]> => {

    const response = await api.get<PerformanceTrend[]>(
        '/analytics/trend',
        { params: { hours }, signal }
    );

    return response.data;
};

export const getEndpointPerformance = async (
    hours: number = 24,
    signal?: AbortSignal
): Promise<EndpointPerformance[]> => {

    const response = await api.get<EndpointPerformance[]>(
        '/analytics/endpoints',
        { params: { hours }, signal }
    );

    return response.data;
};

export const getMethodBottlenecks = async (
    hours: number = 24,
    signal?: AbortSignal
): Promise<MethodBottleneck[]> => {

    const response = await api.get<MethodBottleneck[]>(
        '/analytics/bottlenecks',
        { params: { hours }, signal }
    );

    return response.data;
};

export const getQueueStats = async (
    signal?: AbortSignal
): Promise<QueueStats> => {

    const response = await api.get<QueueStats>(
        '/traces/queue/stats',
        { signal }
    );

    return response.data;
};

// Request tracing APIs

export const getAllTraces = async (
    signal?: AbortSignal
): Promise<RequestTrace[]> => {

    const response = await api.get<RequestTrace[]>(
        '/traces',
        { signal }
    );

    return response.data;
};

export const getTraceById = async (
    traceId: string,
    signal?: AbortSignal
): Promise<RequestTrace> => {

    const traces = await getAllTraces(signal);

    const trace = traces.find(
        item => item.traceId === traceId
    );

    if (!trace) {
        throw new Error('Request trace not found');
    }

    return trace;
};

export const getMethodTraces = async (
    traceId: string,
    signal?: AbortSignal
): Promise<MethodTrace[]> => {

    const response = await api.get<MethodTrace[]>(
        `/traces/${encodeURIComponent(traceId)}/methods`,
        { signal }
    );

    return response.data;
};

export const getTraceTree = async (
    traceId: string,
    signal?: AbortSignal
): Promise<TraceTreeNode[]> => {

    const response = await api.get<TraceTreeNode[]>(
        `/traces/${encodeURIComponent(traceId)}/tree`,
        { signal }
    );

    return response.data;
};

export default api;