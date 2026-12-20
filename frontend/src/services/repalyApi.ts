import axios from 'axios';

import type {
    ReplayHistory,
    ReplayableTrace
} from '../types/replay';

const replayApi = axios.create({
    baseURL: '/api',
    timeout: 30000,
    headers: {
        Accept: 'application/json'
    }
});

const ALLOWED_ENDPOINTS = new Set([
    '/api/demo/fast',
    '/api/demo/slow',
    '/api/demo/orders',
    '/api/demo/error'
]);

export async function getReplayableTraces(
    signal?: AbortSignal
): Promise<ReplayableTrace[]> {

    const response =
        await replayApi.get<ReplayableTrace[]>(
            '/traces',
            { signal }
        );

    return response.data
        .filter(trace =>
            trace.requestMethod === 'GET' &&
            ALLOWED_ENDPOINTS.has(trace.requestUri)
        )
        .sort((a, b) =>
            new Date(b.timestamp).getTime() -
            new Date(a.timestamp).getTime()
        );
}

export async function executeReplay(
    traceId: string
): Promise<ReplayHistory> {

    const response =
        await replayApi.post<ReplayHistory>(
            `/replay/${encodeURIComponent(traceId)}`
        );

    return response.data;
}

export async function getReplayHistory(
    signal?: AbortSignal
): Promise<ReplayHistory[]> {

    const response =
        await replayApi.get<ReplayHistory[]>(
            '/replay/history',
            { signal }
        );

    return response.data;
}

export async function getReplayById(
    id: number
): Promise<ReplayHistory> {

    const response =
        await replayApi.get<ReplayHistory>(
            `/replay/history/${id}`
        );

    return response.data;
}

export async function getHistoryByTraceId(
    traceId: string
): Promise<ReplayHistory[]> {

    const response =
        await replayApi.get<ReplayHistory[]>(
            `/replay/history/trace/${encodeURIComponent(traceId)}`
        );

    return response.data;
}