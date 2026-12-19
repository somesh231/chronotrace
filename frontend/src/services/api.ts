import axios from 'axios';

import type {
    PerformanceSummary,
    PerformanceTrend,
    EndpointPerformance,
    MethodBottleneck,
    QueueStats
} from '../types/analytics';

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
        {
            params: { hours },
            signal
        }
    );

    return response.data;
};

export const getPerformanceTrend = async (
    hours: number = 24,
    signal?: AbortSignal
): Promise<PerformanceTrend[]> => {

    const response = await api.get<PerformanceTrend[]>(
        '/analytics/trend',
        {
            params: { hours },
            signal
        }
    );

    return response.data;
};

export const getEndpointPerformance = async (
    hours: number = 24,
    signal?: AbortSignal
): Promise<EndpointPerformance[]> => {

    const response = await api.get<EndpointPerformance[]>(
        '/analytics/endpoints',
        {
            params: { hours },
            signal
        }
    );

    return response.data;
};

export const getMethodBottlenecks = async (
    hours: number = 24,
    signal?: AbortSignal
): Promise<MethodBottleneck[]> => {

    const response = await api.get<MethodBottleneck[]>(
        '/analytics/bottlenecks',
        {
            params: { hours },
            signal
        }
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

export default api;