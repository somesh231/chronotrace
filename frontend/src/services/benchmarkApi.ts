import axios from 'axios';

import type {
    BenchmarkRequest,
    BenchmarkResponse,
    CreateBaselineRequest,
    BaselineResponse,
    RegressionReport
} from '../types/benchmark';

const api = axios.create({
    baseURL: '/api/benchmarks',
    timeout: 30000,
    headers: {
        Accept: 'application/json'
    }
});

export async function runBenchmark(
    request: BenchmarkRequest
): Promise<BenchmarkResponse> {

    const response = await api.post<BenchmarkResponse>(
        '/run',
        request,
        {
            timeout: 1800000
        }
    );

    return response.data;
}

export async function getBenchmarkHistory(
    signal?: AbortSignal
): Promise<BenchmarkResponse[]> {

    const response = await api.get<BenchmarkResponse[]>(
        '/history',
        { signal }
    );

    return response.data;
}

export async function getBenchmark(
    benchmarkId: string
): Promise<BenchmarkResponse> {

    const response = await api.get<BenchmarkResponse>(
        `/history/${encodeURIComponent(benchmarkId)}`
    );

    return response.data;
}

export async function getBenchmarkHistoryByEndpoint(
    endpoint: string
): Promise<BenchmarkResponse[]> {

    const response = await api.get<BenchmarkResponse[]>(
        '/history/endpoint',
        {
            params: { endpoint }
        }
    );

    return response.data;
}

export async function createBaseline(
    request: CreateBaselineRequest
): Promise<BaselineResponse> {

    const response = await api.post<BaselineResponse>(
        '/baselines',
        request
    );

    return response.data;
}

export async function getBaselines(
    signal?: AbortSignal
): Promise<BaselineResponse[]> {

    const response = await api.get<BaselineResponse[]>(
        '/baselines',
        { signal }
    );

    return response.data;
}

export async function deleteBaseline(
    baselineId: string
): Promise<void> {

    await api.delete(
        `/baselines/${encodeURIComponent(baselineId)}`
    );
}

export async function compareBenchmark(
    baselineId: string,
    benchmarkId: string
): Promise<RegressionReport> {

    const response = await api.get<RegressionReport>(
        `/baselines/${encodeURIComponent(baselineId)}/compare`,
        {
            params: { benchmarkId }
        }
    );

    return response.data;
}