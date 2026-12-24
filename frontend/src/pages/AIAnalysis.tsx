import {
    useEffect,
    useRef,
    useState
} from "react";

import axios from "axios";

import {
    Sparkles,
    RefreshCw,
    Loader2,
    AlertCircle,
    BrainCircuit
} from "lucide-react";

import {
    getBaselines,
    getBenchmarkHistory
} from "../services/benchmarkApi";

import {
    generateAIAnalysis,
    getAIHistory,
    getAIAnalysisById,
    getAIUsageStats,
    invalidateAICache
} from "../services/aiApi";

import type {
    AIAnalysisResult,
    AIAnalysisHistoryResponse,
    AIUsageStats
} from "../types/ai";

import AIUsageCards from "../components/AIUsageCards";
import AIAnalysisReport from "../components/AIAnalysisReport";
import AIAnalysisHistory from "../components/AIAnalysisHistory";

type Baseline = Awaited<
    ReturnType<typeof getBaselines>
>[number];

type Benchmark = Awaited<
    ReturnType<typeof getBenchmarkHistory>
>[number];

function getErrorMessage(error: unknown): string {

    if (axios.isAxiosError(error)) {

        const responseData = error.response?.data;

        if (typeof responseData?.detail === "string") {
            return responseData.detail;
        }

        if (typeof responseData?.message === "string") {
            return responseData.message;
        }

        return error.message;
    }

    if (error instanceof Error) {
        return error.message;
    }

    return "An unexpected error occurred.";
}

export default function AIAnalysis() {

    const [baselines, setBaselines] =
        useState<Baseline[]>([]);

    const [benchmarks, setBenchmarks] =
        useState<Benchmark[]>([]);

    const [baselineId, setBaselineId] =
        useState("");

    const [benchmarkId, setBenchmarkId] =
        useState("");

    const [result, setResult] =
        useState<AIAnalysisResult | null>(null);

    const [history, setHistory] =
        useState<AIAnalysisHistoryResponse[]>([]);

    const [usage, setUsage] =
        useState<AIUsageStats | null>(null);

    const [loading, setLoading] =
        useState(true);

    const [busy, setBusy] =
        useState(false);

    const [error, setError] =
        useState<string | null>(null);

    const [notice, setNotice] =
        useState<string | null>(null);

    const [elapsedSeconds, setElapsedSeconds] =
        useState(0);

    const [activeOperation, setActiveOperation] =
        useState("");

    const operationRef = useRef(false);

    const selectedBaseline = baselines.find(
        item => item.baselineId === baselineId
    );

    const compatibleBenchmarks = benchmarks.filter(
        item =>
            selectedBaseline !== undefined &&
            item.endpoint === selectedBaseline.endpoint &&
            item.requestMethod === selectedBaseline.requestMethod &&
            item.benchmarkId !== selectedBaseline.benchmarkId
    );

    const selectedBenchmark = compatibleBenchmarks.find(
        item => item.benchmarkId === benchmarkId
    );

    const selectionValid =
        selectedBaseline !== undefined &&
        selectedBenchmark !== undefined;

    // Load page data when the component mounts.

    useEffect(() => {

        const controller = new AbortController();

        async function loadPageData() {

            try {

                setLoading(true);

                const [
                    baselineData,
                    benchmarkData,
                    historyData,
                    usageData
                ] = await Promise.all([

                    getBaselines(controller.signal),

                    getBenchmarkHistory(controller.signal),

                    getAIHistory(controller.signal),

                    getAIUsageStats(controller.signal)

                ]);

                if (controller.signal.aborted) {
                    return;
                }

                setBaselines(baselineData);

                setBenchmarks(benchmarkData);

                setHistory(historyData);

                setUsage(usageData);

            } catch (requestError) {

                if (!controller.signal.aborted) {

                    setError(
                        getErrorMessage(requestError)
                    );
                }

            } finally {

                if (!controller.signal.aborted) {
                    setLoading(false);
                }
            }
        }

        void loadPageData();

        return () => controller.abort();

    }, []);

    // Track how long an operation has been running.

    useEffect(() => {

        if (!busy) {
            return;
        }

        const startedAt = Date.now();

        const timer = window.setInterval(() => {

            setElapsedSeconds(
                Math.floor((Date.now() - startedAt) / 1000)
            );

        }, 1000);

        return () => window.clearInterval(timer);

    }, [busy]);

    function beginOperation(operation: string): boolean {

        if (operationRef.current) {
            return false;
        }

        operationRef.current = true;

        setBusy(true);

        setElapsedSeconds(0);

        setActiveOperation(operation);

        setError(null);

        setNotice(null);

        return true;
    }

    function finishOperation() {

        operationRef.current = false;

        setBusy(false);

        setActiveOperation("");
    }

    async function refreshMetadata() {

        const [historyData, usageData] =
            await Promise.all([

                getAIHistory(),

                getAIUsageStats()

            ]);

        setHistory(historyData);

        setUsage(usageData);
    }

    async function handleRefresh() {

        if (!beginOperation("Refreshing dashboard")) {
            return;
        }

        try {

            const [
                baselineData,
                benchmarkData,
                historyData,
                usageData
            ] = await Promise.all([

                getBaselines(),

                getBenchmarkHistory(),

                getAIHistory(),

                getAIUsageStats()

            ]);

            setBaselines(baselineData);

            setBenchmarks(benchmarkData);

            setHistory(historyData);

            setUsage(usageData);

        } catch (requestError) {

            setError(getErrorMessage(requestError));

        } finally {

            finishOperation();
        }
    }

    async function handleGenerate(forceRefresh = false) {

        if (!selectionValid) {

            setError(
                "Please select a baseline and a compatible benchmark."
            );

            return;
        }

        if (!beginOperation(
            forceRefresh
                ? "Regenerating AI report"
                : "Generating AI report"
        )) {
            return;
        }

        try {

            const analysisResult =
                await generateAIAnalysis(

                    baselineId,

                    benchmarkId,

                    forceRefresh

                );

            setResult(analysisResult);

            if (analysisResult.source === "CACHE") {

                setNotice(
                    "Cached report retrieved. No additional AI tokens used."
                );

            } else if (
                analysisResult.source === "RULE_BASED"
            ) {

                setNotice(
                    "Gemini analysis was unavailable. Showing rule-based results."
                );

            } else {

                setNotice(
                    "AI report generated successfully."
                );
            }

            try {

                await refreshMetadata();

            } catch {

                setError(
                    "The report was generated, but usage statistics " +
                    "could not be refreshed."
                );
            }

        } catch (requestError) {

            setError(getErrorMessage(requestError));

        } finally {

            finishOperation();
        }
    }

    async function handleViewHistory(
        analysisId: string
    ) {

        if (!beginOperation("Loading saved report")) {
            return;
        }

        try {

            const savedResult =
                await getAIAnalysisById(analysisId);

            setResult(savedResult);

            setNotice(
                "Historical report loaded. No new AI request was made."
            );

        } catch (requestError) {

            setError(getErrorMessage(requestError));

        } finally {

            finishOperation();
        }
    }

    async function handleInvalidate(
        analysisId: string
    ) {

        const confirmed = window.confirm(

            "Invalidate the cached analysis? " +
            "The historical report will remain available."

        );

        if (!confirmed) {
            return;
        }

        if (!beginOperation("Invalidating cache")) {
            return;
        }

        try {

            await invalidateAICache(analysisId);

            setNotice("Cache invalidated successfully.");

            try {

                await refreshMetadata();

            } catch {

                setError(
                    "Cache was invalidated, but dashboard refresh failed."
                );
            }

        } catch (requestError) {

            setError(getErrorMessage(requestError));

        } finally {

            finishOperation();
        }
    }

    return (

        <div className="space-y-6 text-slate-100">

            {/* Page heading */}

            <div className="flex flex-wrap items-center
                            justify-between gap-4">

                <div>

                    <h1 className="flex items-center gap-3
                                   text-2xl font-bold">

                        <BrainCircuit
                            size={28}
                            className="text-violet-400"
                        />

                        AI Performance Intelligence

                    </h1>

                    <p className="mt-2 text-sm text-slate-400">

                        Analyse performance regressions using
                        benchmark evidence and Google Gemini.

                    </p>

                </div>

                <button
                    type="button"
                    disabled={busy || loading}
                    onClick={() => void handleRefresh()}
                    className="flex items-center gap-2 rounded-lg
                               border border-slate-700 bg-slate-900
                               px-4 py-2 text-sm hover:bg-slate-800
                               disabled:opacity-50"
                >

                    <RefreshCw size={16} />

                    Refresh

                </button>

            </div>

            {/* Error and success messages */}

            {error && (

                <div className="flex items-start gap-3 rounded-xl
                                border border-red-500/30
                                bg-red-500/10 p-4 text-red-300">

                    <AlertCircle size={20} className="shrink-0" />

                    <p className="text-sm">{error}</p>

                </div>

            )}

            {notice && (

                <div className="rounded-xl border border-cyan-500/20
                                bg-cyan-500/10 p-4 text-sm
                                text-cyan-300">

                    {notice}

                </div>

            )}

            {loading ? (

                <div className="flex items-center justify-center
                                gap-3 py-24 text-slate-400">

                    <Loader2 className="animate-spin" />

                    Loading AI dashboard...

                </div>

            ) : (

                <>

                    <AIUsageCards stats={usage} />

                    {/* Benchmark selection */}

                    <div className="rounded-xl border border-slate-800
                                    bg-slate-900 p-5">

                        <h2 className="flex items-center gap-2
                                       text-lg font-semibold">

                            <Sparkles
                                size={21}
                                className="text-violet-400"
                            />

                            Generate Performance Analysis

                        </h2>

                        <div className="mt-5 grid grid-cols-1
                                        gap-5 lg:grid-cols-2">

                            <div>

                                <label
                                    htmlFor="baseline"
                                    className="mb-2 block text-sm
                                               text-slate-400"
                                >

                                    Select Baseline

                                </label>

                                <select
                                    id="baseline"
                                    value={baselineId}
                                    disabled={busy}
                                    onChange={event => {

                                        setBaselineId(event.target.value);

                                        setBenchmarkId("");

                                        setResult(null);

                                        setNotice(null);

                                        setError(null);
                                    }}
                                    className="w-full rounded-lg
                                               border border-slate-700
                                               bg-slate-800 p-3
                                               text-sm text-white
                                               outline-none
                                               focus:border-violet-500"
                                >

                                    <option value="">
                                        Choose a baseline
                                    </option>

                                    {baselines.map(item => (

                                        <option
                                            key={item.baselineId}
                                            value={item.baselineId}
                                        >

                                            {item.name} — {item.endpoint}

                                        </option>

                                    ))}

                                </select>

                            </div>

                            <div>

                                <label
                                    htmlFor="benchmark"
                                    className="mb-2 block text-sm
                                               text-slate-400"
                                >

                                    Select Current Benchmark

                                </label>

                                <select
                                    id="benchmark"
                                    value={benchmarkId}
                                    disabled={
                                        busy || !selectedBaseline
                                    }
                                    onChange={event => {

                                        setBenchmarkId(event.target.value);

                                        setResult(null);

                                        setNotice(null);

                                        setError(null);
                                    }}
                                    className="w-full rounded-lg
                                               border border-slate-700
                                               bg-slate-800 p-3
                                               text-sm text-white
                                               outline-none
                                               focus:border-violet-500
                                               disabled:opacity-50"
                                >

                                    <option value="">
                                        Choose a benchmark
                                    </option>

                                    {compatibleBenchmarks.map(item => (

                                        <option
                                            key={item.benchmarkId}
                                            value={item.benchmarkId}
                                        >

                                            {item.endpoint} — {
                                            item.statistics.average
                                                ?.toFixed(2) ?? "N/A"
                                        } ms — {
                                            new Date(
                                                item.startedAt
                                            ).toLocaleString()
                                        }

                                        </option>

                                    ))}

                                </select>

                            </div>

                        </div>

                        {selectedBaseline &&
                            compatibleBenchmarks.length === 0 && (

                                <p className="mt-3 text-sm text-amber-400">

                                    No compatible benchmark was found in
                                    recent benchmark history.

                                </p>

                            )}

                        {selectedBenchmark && (

                            <div className="mt-4 rounded-lg
                                            bg-slate-800/60 p-4
                                            text-sm text-slate-400">

                                <p>
                                    Benchmark status:
                                    {" "}
                                    {selectedBenchmark.status}
                                </p>

                                <p className="mt-1">
                                    Iterations:
                                    {" "}
                                    {selectedBenchmark.iterations}
                                </p>

                                <p className="mt-1">
                                    Warm-up runs:
                                    {" "}
                                    {selectedBenchmark.warmupRuns}
                                </p>

                            </div>

                        )}

                        <div className="mt-5 flex flex-wrap gap-3">

                            <button
                                type="button"
                                disabled={busy || !selectionValid}
                                onClick={() =>
                                    void handleGenerate(false)
                                }
                                className="flex items-center gap-2
                                           rounded-lg bg-violet-600
                                           px-5 py-3 text-sm font-medium
                                           hover:bg-violet-500
                                           disabled:cursor-not-allowed
                                           disabled:opacity-40"
                            >

                                <Sparkles size={18} />

                                Generate AI Analysis

                            </button>

                            <button
                                type="button"
                                disabled={busy || !selectionValid}
                                onClick={() => {

                                    const confirmed = window.confirm(

                                        "Generate a fresh report? " +
                                        "This may consume additional AI tokens."

                                    );

                                    if (confirmed) {
                                        void handleGenerate(true);
                                    }
                                }}
                                className="flex items-center gap-2
                                           rounded-lg border
                                           border-slate-700 bg-slate-800
                                           px-5 py-3 text-sm
                                           hover:bg-slate-700
                                           disabled:cursor-not-allowed
                                           disabled:opacity-40"
                            >

                                <RefreshCw size={18} />

                                Force Regenerate

                            </button>

                        </div>

                    </div>

                    {/* Operation progress */}

                    {busy && (

                        <div className="flex flex-col items-center
                                        justify-center rounded-xl
                                        border border-slate-800
                                        bg-slate-900 py-12">

                            <Loader2
                                size={36}
                                className="animate-spin text-violet-400"
                            />

                            <p className="mt-4 font-medium">
                                {activeOperation}...
                            </p>

                            <p className="mt-2 text-sm text-slate-400">

                                Elapsed time: {elapsedSeconds}s

                            </p>

                            <p className="mt-2 text-xs text-slate-500">

                                AI generation may take several seconds.

                            </p>

                        </div>

                    )}

                    {/* Complete analysis */}

                    {result && (

                        <AIAnalysisReport result={result} />

                    )}

                    {/* Historical reports */}

                    <AIAnalysisHistory
                        history={history}
                        selectedAnalysisId={result?.analysisId}
                        busy={busy}
                        onView={id =>
                            void handleViewHistory(id)
                        }
                        onInvalidate={id =>
                            void handleInvalidate(id)
                        }
                    />

                </>

            )}

        </div>
    );
}