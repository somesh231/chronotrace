import { useEffect, useState } from 'react';

import {
    Play,
    RefreshCw,
    LoaderCircle,
    FlaskConical,
    Database,
    GitCompare,
    Trash2,
    BookmarkPlus
} from 'lucide-react';

import axios from 'axios';

import BenchmarkResult from '../components/BenchmarkResult';
import RegressionComparison from '../components/RegressionComparison';
import MetricCard from '../components/MetricCard';

import {
    runBenchmark,
    getBenchmarkHistory,
    getBaselines,
    createBaseline,
    deleteBaseline,
    compareBenchmark
} from '../services/benchmarkApi';

import type {
    BenchmarkResponse,
    BaselineResponse,
    RegressionReport
} from '../types/benchmark';

const ENDPOINTS = [
    '/api/demo/fast',
    '/api/demo/slow',
    '/api/demo/orders',
    '/api/demo/error'
];

const inputClass =
    'w-full rounded-lg border border-slate-700 ' +
    'bg-slate-950 px-3 py-2 text-white outline-none ' +
    'focus:border-cyan-500 disabled:opacity-50';

const buttonClass =
    'rounded-lg bg-cyan-600 px-4 py-2 font-medium ' +
    'text-white hover:bg-cyan-500 disabled:opacity-50 ' +
    'disabled:cursor-not-allowed';

function getErrorMessage(error: unknown): string {

    if (axios.isAxiosError(error)) {

        if (error.response?.status === 429) {
            return 'Another benchmark is already running.';
        }

        if (error.response?.status === 400) {

            return error.response.data?.message
                || 'Invalid configuration or ineligible benchmark.';
        }

        if (error.response?.status === 404) {
            return 'Benchmark or baseline was not found.';
        }

        return error.message;
    }

    return error instanceof Error
        ? error.message
        : 'An unexpected error occurred.';
}

export default function Benchmarks() {

    const [endpoint, setEndpoint] =
        useState('/api/demo/orders');

    const [iterations, setIterations] = useState(20);

    const [warmupRuns, setWarmupRuns] = useState(3);

    const [history, setHistory] =
        useState<BenchmarkResponse[]>([]);

    const [baselines, setBaselines] =
        useState<BaselineResponse[]>([]);

    const [selectedBenchmark, setSelectedBenchmark] =
        useState<BenchmarkResponse | null>(null);

    const [baselineName, setBaselineName] = useState('');

    const [threshold, setThreshold] = useState(10);

    const [selectedBaselineId, setSelectedBaselineId] =
        useState('');

    const [report, setReport] =
        useState<RegressionReport | null>(null);

    const [loading, setLoading] = useState(true);

    const [running, setRunning] = useState(false);

    const [saving, setSaving] = useState(false);

    const [comparing, setComparing] = useState(false);

    const [deleting, setDeleting] =
        useState<string | null>(null);

    const [error, setError] = useState<string | null>(null);

    const [refreshKey, setRefreshKey] = useState(0);

    const busy =
        running || saving || comparing || deleting !== null;

    useEffect(() => {

        const controller = new AbortController();

        async function loadData() {

            setLoading(true);
            setError(null);

            try {

                const [historyData, baselineData] =
                    await Promise.all([

                        getBenchmarkHistory(controller.signal),

                        getBaselines(controller.signal)

                    ]);

                if (!controller.signal.aborted) {

                    setHistory(historyData);
                    setBaselines(baselineData);
                }

            } catch (error) {

                if (!controller.signal.aborted) {
                    setError(getErrorMessage(error));
                }

            } finally {

                if (!controller.signal.aborted) {
                    setLoading(false);
                }
            }
        }

        void loadData();

        return () => controller.abort();

    }, [refreshKey]);

    const eligibleBaseline =

        selectedBenchmark !== null

        && selectedBenchmark.status === 'COMPLETED'

        && selectedBenchmark.iterations >= 10

        && selectedBenchmark.warmupFailures === 0

        && selectedBenchmark.statistics.totalRequests
        === selectedBenchmark.iterations

        && selectedBenchmark.statistics.successfulRequests
        === selectedBenchmark.iterations

        && selectedBenchmark.statistics.measuredRequests
        === selectedBenchmark.iterations

        && selectedBenchmark.statistics.failedRequests === 0

        && (selectedBenchmark.statistics.average ?? 0) > 0

        && (selectedBenchmark.statistics.p95 ?? 0) > 0;

    const compatibleBaselines = baselines.filter(baseline =>

        selectedBenchmark !== null

        && baseline.endpoint === selectedBenchmark.endpoint

        && baseline.requestMethod === selectedBenchmark.requestMethod

        && baseline.benchmarkId !== selectedBenchmark.benchmarkId

    );

    const validConfiguration =

        Number.isInteger(iterations)

        && iterations >= 1

        && iterations <= 100

        && Number.isInteger(warmupRuns)

        && warmupRuns >= 0

        && warmupRuns <= 10;

    function selectBenchmark(benchmark: BenchmarkResponse) {

        setSelectedBenchmark(benchmark);

        setSelectedBaselineId('');

        setReport(null);
    }

    async function handleRunBenchmark() {

        if (busy || loading || !validConfiguration) {
            return;
        }

        setRunning(true);
        setError(null);
        setReport(null);

        try {

            const result = await runBenchmark({

                endpoint,

                iterations,

                warmupRuns

            });

            selectBenchmark(result);

            setHistory(previous => [

                result,

                ...previous.filter(item =>
                    item.benchmarkId !== result.benchmarkId
                )

            ].slice(0, 50));

        } catch (error) {

            setError(getErrorMessage(error));

        } finally {

            setRunning(false);
        }
    }

    async function handleCreateBaseline() {

        if (!selectedBenchmark ||
            !eligibleBaseline ||
            !baselineName.trim() ||
            baselineName.trim().length > 255 ||
            !Number.isFinite(threshold) ||
            threshold < 0 ||
            threshold > 100 ||
            busy) {

            return;
        }

        setSaving(true);
        setError(null);

        try {

            const baseline = await createBaseline({

                name: baselineName.trim(),

                benchmarkId: selectedBenchmark.benchmarkId,

                regressionThreshold: threshold

            });

            setBaselines(previous =>
                [baseline, ...previous].slice(0, 100)
            );

            setBaselineName('');

        } catch (error) {

            setError(getErrorMessage(error));

        } finally {

            setSaving(false);
        }
    }

    async function handleCompare() {

        if (!selectedBenchmark ||
            !selectedBaselineId ||
            !compatibleBaselines.some(baseline =>
                baseline.baselineId === selectedBaselineId
            ) ||
            busy) {

            return;
        }

        setComparing(true);
        setError(null);
        setReport(null);

        try {

            const result = await compareBenchmark(

                selectedBaselineId,

                selectedBenchmark.benchmarkId

            );

            setReport(result);

        } catch (error) {

            setError(getErrorMessage(error));

        } finally {

            setComparing(false);
        }
    }

    async function handleDeleteBaseline(
        baselineId: string
    ) {

        if (busy) {
            return;
        }

        const confirmed = window.confirm(
            'Delete this baseline? Its benchmark history will remain.'
        );

        if (!confirmed) {
            return;
        }

        setDeleting(baselineId);
        setError(null);

        try {

            await deleteBaseline(baselineId);

            setBaselines(previous =>
                previous.filter(item =>
                    item.baselineId !== baselineId
                )
            );

            if (selectedBaselineId === baselineId) {
                setSelectedBaselineId('');
                setReport(null);
            }

        } catch (error) {

            setError(getErrorMessage(error));

        } finally {

            setDeleting(null);
        }
    }

    return (
        <div className="space-y-6">

            {/* Page header */}

            <div className="flex flex-wrap items-center justify-between gap-4">

                <div>

                    <h1 className="text-3xl font-bold text-white">
                        Benchmark Lab
                    </h1>

                    <p className="mt-1 text-slate-400">
                        Execute benchmarks and detect performance regressions.
                    </p>

                </div>

                <button
                    disabled={loading || busy}
                    onClick={() => setRefreshKey(value => value + 1)}
                    className="flex items-center gap-2 rounded-lg border border-slate-700 px-4 py-2 hover:bg-slate-800 disabled:opacity-50"
                >

                    <RefreshCw size={16} />

                    Refresh

                </button>

            </div>

            {/* Errors */}

            {error && (

                <div
                    role="alert"
                    className="rounded-lg border border-red-900 bg-red-950/40 p-4 text-red-300"
                >
                    {error}
                </div>

            )}

            {/* Overview cards */}

            <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">

                <MetricCard
                    title="Recent Benchmarks"
                    value={history.length}
                    description="Latest 50 saved reports"
                    icon={FlaskConical}
                />

                <MetricCard
                    title="Saved Baselines"
                    value={baselines.length}
                    description="Latest 100 reference baselines"
                    icon={Database}
                    color="text-purple-400"
                />

                <MetricCard
                    title="Completed Benchmarks"
                    value={history.filter(item =>
                        item.status === 'COMPLETED'
                    ).length}
                    description="Completed runs in recent history"
                    icon={GitCompare}
                    color="text-emerald-400"
                />

            </div>

            {/* Benchmark configuration */}

            <div className="rounded-xl border border-slate-800 bg-slate-900 p-6">

                <h2 className="mb-5 text-xl font-semibold">
                    Benchmark Configuration
                </h2>

                <div className="grid gap-5 md:grid-cols-3">

                    <div>

                        <label className="mb-2 block text-sm text-slate-400">
                            Target Endpoint
                        </label>

                        <select
                            className={inputClass}
                            value={endpoint}
                            disabled={busy}
                            onChange={event =>
                                setEndpoint(event.target.value)
                            }
                        >

                            {ENDPOINTS.map(item => (

                                <option key={item} value={item}>
                                    GET {item}
                                </option>

                            ))}

                        </select>

                    </div>

                    <div>

                        <label className="mb-2 block text-sm text-slate-400">
                            Measured Iterations
                        </label>

                        <input
                            type="number"
                            min={1}
                            max={100}
                            className={inputClass}
                            value={iterations}
                            disabled={busy}
                            onChange={event =>
                                setIterations(Number(event.target.value))
                            }
                        />

                    </div>

                    <div>

                        <label className="mb-2 block text-sm text-slate-400">
                            Warm-up Runs
                        </label>

                        <input
                            type="number"
                            min={0}
                            max={10}
                            className={inputClass}
                            value={warmupRuns}
                            disabled={busy}
                            onChange={event =>
                                setWarmupRuns(Number(event.target.value))
                            }
                        />

                    </div>

                </div>

                <p className="mt-4 text-sm text-slate-400">

                    Total HTTP requests: {

                    validConfiguration
                        ? iterations + warmupRuns
                        : 'Invalid configuration'

                }

                </p>

                <button
                    onClick={handleRunBenchmark}
                    disabled={busy || loading || !validConfiguration}
                    className={`${buttonClass} mt-5 flex items-center gap-2`}
                >

                    {running ? (

                        <>
                            <LoaderCircle
                                size={18}
                                className="animate-spin"
                            />
                            Running Benchmark...
                        </>

                    ) : (

                        <>
                            <Play size={18} />
                            Run Benchmark
                        </>

                    )}

                </button>

                {running && (

                    <p className="mt-3 text-sm text-cyan-400">

                        Executing warm-up and measured requests.
                        Large benchmarks may take several minutes.

                    </p>

                )}

            </div>

            {/* Benchmark result */}

            {selectedBenchmark && (

                <>

                    <BenchmarkResult
                        benchmark={selectedBenchmark}
                    />

                    {/* Create baseline */}

                    <div className="rounded-xl border border-slate-800 bg-slate-900 p-6">

                        <h2 className="mb-4 text-xl font-semibold">
                            Save as Performance Baseline
                        </h2>

                        {!eligibleBaseline && (

                            <p className="mb-4 text-sm text-amber-400">

                                Baselines require at least 10 complete,
                                successful measurements, positive average
                                and P95 latency, and no warm-up failures.

                            </p>

                        )}

                        <div className="grid gap-4 md:grid-cols-2">

                            <div>

                                <label className="mb-2 block text-sm text-slate-400">
                                    Baseline Name
                                </label>

                                <input
                                    className={inputClass}
                                    value={baselineName}
                                    maxLength={255}
                                    disabled={busy}
                                    placeholder="Orders API Version 1.0"
                                    onChange={event =>
                                        setBaselineName(event.target.value)
                                    }
                                />

                            </div>

                            <div>

                                <label className="mb-2 block text-sm text-slate-400">
                                    Allowed Regression (%)
                                </label>

                                <input
                                    type="number"
                                    min={0}
                                    max={100}
                                    step={0.1}
                                    className={inputClass}
                                    value={threshold}
                                    disabled={busy}
                                    onChange={event =>
                                        setThreshold(Number(event.target.value))
                                    }
                                />

                            </div>

                        </div>

                        <button
                            onClick={handleCreateBaseline}
                            disabled={
                                busy ||
                                !eligibleBaseline ||
                                !baselineName.trim() ||
                                !Number.isFinite(threshold) ||
                                threshold < 0 ||
                                threshold > 100
                            }
                            className={`${buttonClass} mt-5 flex items-center gap-2`}
                        >

                            <BookmarkPlus size={18} />

                            {saving ? 'Saving...' : 'Save Baseline'}

                        </button>

                    </div>

                    {/* Compare against baseline */}

                    <div className="rounded-xl border border-slate-800 bg-slate-900 p-6">

                        <h2 className="mb-4 text-xl font-semibold">
                            Compare Against Baseline
                        </h2>

                        <select
                            className={inputClass}
                            value={selectedBaselineId}
                            disabled={busy}
                            onChange={event => {

                                setSelectedBaselineId(event.target.value);

                                setReport(null);
                            }}
                        >

                            <option value="">
                                Select a performance baseline
                            </option>

                            {compatibleBaselines.map(baseline => (

                                <option
                                    key={baseline.baselineId}
                                    value={baseline.baselineId}
                                >

                                    {baseline.name}
                                    {' — '}
                                    {baseline.regressionThreshold}% threshold

                                </option>

                            ))}

                        </select>

                        {compatibleBaselines.length === 0 && (

                            <p className="mt-3 text-sm text-slate-400">

                                No other baseline is available for this endpoint.

                            </p>

                        )}

                        <p className="mt-3 text-xs text-slate-500">

                            Both benchmarks must use identical iteration
                            and warm-up counts.

                        </p>

                        <button
                            onClick={handleCompare}
                            disabled={busy || !selectedBaselineId}
                            className={`${buttonClass} mt-4 flex items-center gap-2`}
                        >

                            <GitCompare size={18} />

                            {comparing
                                ? 'Comparing...'
                                : 'Compare Performance'}

                        </button>

                    </div>

                </>

            )}

            {/* Regression report */}

            {report && (

                <RegressionComparison report={report} />

            )}

            {/* Benchmark history */}

            <div className="rounded-xl border border-slate-800 bg-slate-900 p-6">

                <h2 className="mb-5 text-xl font-semibold">
                    Benchmark History
                </h2>

                {loading ? (

                    <p className="text-slate-400">
                        Loading benchmark history...
                    </p>

                ) : history.length === 0 ? (

                    <p className="text-slate-400">
                        No benchmark history available.
                    </p>

                ) : (

                    <div className="overflow-x-auto">

                        <table className="w-full text-left text-sm">

                            <thead className="border-b border-slate-700 text-slate-400">

                            <tr>
                                <th className="p-3">Endpoint</th>
                                <th className="p-3">Iterations</th>
                                <th className="p-3">Average</th>
                                <th className="p-3">P95</th>
                                <th className="p-3">Success</th>
                                <th className="p-3">Status</th>
                                <th className="p-3">Date</th>
                                <th className="p-3">Action</th>
                            </tr>

                            </thead>

                            <tbody>

                            {history.map(item => (

                                <tr
                                    key={item.benchmarkId}
                                    className={`border-b border-slate-800 ${
                                        selectedBenchmark?.benchmarkId
                                        === item.benchmarkId
                                            ? 'bg-cyan-950/30'
                                            : ''
                                    }`}
                                >

                                    <td className="p-3">
                                        {item.endpoint}
                                    </td>

                                    <td className="p-3">
                                        {item.iterations}
                                    </td>

                                    <td className="p-3">

                                        {item.statistics.average == null
                                            ? 'N/A'
                                            : `${item.statistics.average.toFixed(2)} ms`}

                                    </td>

                                    <td className="p-3">

                                        {item.statistics.p95 == null
                                            ? 'N/A'
                                            : `${item.statistics.p95.toFixed(2)} ms`}

                                    </td>

                                    <td className="p-3">

                                        {item.statistics.successRate.toFixed(1)}%

                                    </td>

                                    <td className={`p-3 ${
                                        item.status === 'COMPLETED'
                                            ? 'text-emerald-400'
                                            : item.status === 'FAILED'
                                                ? 'text-red-400'
                                                : 'text-amber-400'
                                    }`}>

                                        {item.status}

                                    </td>

                                    <td className="p-3 text-slate-400">

                                        {new Date(item.startedAt).toLocaleString()}

                                    </td>

                                    <td className="p-3">

                                        <button
                                            disabled={busy}
                                            onClick={() =>
                                                selectBenchmark(item)
                                            }
                                            className="text-cyan-400 hover:underline disabled:opacity-50"
                                        >

                                            View Report

                                        </button>

                                    </td>

                                </tr>

                            ))}

                            </tbody>

                        </table>

                    </div>

                )}

            </div>

            {/* Saved baselines */}

            <div className="rounded-xl border border-slate-800 bg-slate-900 p-6">

                <h2 className="mb-5 text-xl font-semibold">
                    Saved Performance Baselines
                </h2>

                {loading ? (

                    <p className="text-slate-400">
                        Loading baselines...
                    </p>

                ) : baselines.length === 0 ? (

                    <p className="text-slate-400">
                        No performance baselines saved.
                    </p>

                ) : (

                    <div className="overflow-x-auto">

                        <table className="w-full text-left text-sm">

                            <thead className="border-b border-slate-700 text-slate-400">

                            <tr>
                                <th className="p-3">Name</th>
                                <th className="p-3">Endpoint</th>
                                <th className="p-3">Average</th>
                                <th className="p-3">P95</th>
                                <th className="p-3">Threshold</th>
                                <th className="p-3">Action</th>
                            </tr>

                            </thead>

                            <tbody>

                            {baselines.map(baseline => (

                                <tr
                                    key={baseline.baselineId}
                                    className="border-b border-slate-800"
                                >

                                    <td className="p-3 font-medium">
                                        {baseline.name}
                                    </td>

                                    <td className="p-3">
                                        {baseline.endpoint}
                                    </td>

                                    <td className="p-3">

                                        {baseline.averageLatency == null
                                            ? 'N/A'
                                            : `${baseline.averageLatency.toFixed(2)} ms`}

                                    </td>

                                    <td className="p-3">

                                        {baseline.p95 == null
                                            ? 'N/A'
                                            : `${baseline.p95.toFixed(2)} ms`}

                                    </td>

                                    <td className="p-3">
                                        {baseline.regressionThreshold}%
                                    </td>

                                    <td className="p-3">

                                        <button
                                            disabled={busy}
                                            onClick={() =>
                                                handleDeleteBaseline(
                                                    baseline.baselineId
                                                )
                                            }
                                            className="flex items-center gap-2 text-red-400 hover:text-red-300 disabled:opacity-50"
                                        >

                                            <Trash2 size={16} />

                                            {deleting === baseline.baselineId
                                                ? 'Deleting...'
                                                : 'Delete'}

                                        </button>

                                    </td>

                                </tr>

                            ))}

                            </tbody>

                        </table>

                    </div>

                )}

            </div>

        </div>
    );
}