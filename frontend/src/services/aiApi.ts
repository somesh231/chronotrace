import axios from "axios";

import type {
    AIAnalysisResult,
    AIAnalysisHistoryResponse,
    AIUsageStats,
    RootCauseReport
} from "../types/ai";

const aiApi = axios.create({
    baseURL: "/api/ai",
    timeout: 30000,
    headers: {
        Accept: "application/json"
    }
});

export async function generateAIAnalysis(
    baselineId: string,
    benchmarkId: string,
    forceRefresh = false,
    signal?: AbortSignal
): Promise<AIAnalysisResult> {

    const response = await aiApi.post<AIAnalysisResult>(
        "/analyse",
        null,
        {
            params: {
                baselineId,
                benchmarkId,
                forceRefresh
            },
            timeout: 120000,
            signal
        }
    );

    return response.data;
}

export async function getRootCauseReport(
    baselineId: string,
    benchmarkId: string
): Promise<RootCauseReport> {

    const response = await aiApi.get<RootCauseReport>(
        "/root-cause",
        {
            params: {
                baselineId,
                benchmarkId
            }
        }
    );

    return response.data;
}

export async function getAIHistory(
    signal?: AbortSignal
): Promise<AIAnalysisHistoryResponse[]> {

    const response =
        await aiApi.get<AIAnalysisHistoryResponse[]>(
            "/history",
            { signal }
        );

    return response.data;
}

export async function getAIAnalysisById(
    analysisId: string,
    signal?: AbortSignal
): Promise<AIAnalysisResult> {

    const response = await aiApi.get<AIAnalysisResult>(
        `/history/${encodeURIComponent(analysisId)}`,
        { signal }
    );

    return response.data;
}

export async function getAIHistoryByBenchmark(
    benchmarkId: string
): Promise<AIAnalysisHistoryResponse[]> {

    const response =
        await aiApi.get<AIAnalysisHistoryResponse[]>(
            `/history/benchmark/${encodeURIComponent(benchmarkId)}`
        );

    return response.data;
}

export async function getAIUsageStats(
    signal?: AbortSignal
): Promise<AIUsageStats> {

    const response = await aiApi.get<AIUsageStats>(
        "/usage",
        { signal }
    );

    return response.data;
}

export async function invalidateAICache(
    analysisId: string
): Promise<void> {

    await aiApi.delete(
        `/cache/${encodeURIComponent(analysisId)}`
    );
}

export default aiApi;