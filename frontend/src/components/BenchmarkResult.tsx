import {
    Activity,
    Clock,
    Timer,
    TrendingUp,
    CheckCircle,
    AlertTriangle,
    Gauge,
    BarChart3
} from 'lucide-react';

import {
    LineChart,
    Line,
    XAxis,
    YAxis,
    CartesianGrid,
    Tooltip,
    ResponsiveContainer
} from 'recharts';

import { Link } from 'react-router-dom';

import MetricCard from './MetricCard';

import type {
    BenchmarkResponse
} from '../types/benchmark';

interface BenchmarkResultProps {
    benchmark: BenchmarkResponse;
}

function formatLatency(value: number | null): string {

    return value == null
        ? 'N/A'
        : `${value.toFixed(2)} ms`;
}

export default function BenchmarkResult({
                                            benchmark
                                        }: BenchmarkResultProps) {

    const stats = benchmark.statistics;

    const chartData = benchmark.samples.map(sample => ({
        iteration: sample.iteration,
        latency: sample.successful
            ? sample.executionTime
            : null
    }));

    const statusColor =
        benchmark.status === 'COMPLETED'
            ? 'text-emerald-400'
            : benchmark.status === 'FAILED'
                ? 'text-red-400'
                : 'text-amber-400';

    return (
        <div className="space-y-6">

            <div className="rounded-xl border border-slate-800 bg-slate-900 p-5">

                <div className="flex flex-wrap items-center justify-between gap-4">

                    <div>
                        <h2 className="text-xl font-semibold text-white">
                            Benchmark Results
                        </h2>

                        <p className="mt-1 text-sm text-slate-400">
                            {benchmark.requestMethod} {benchmark.endpoint}
                        </p>

                        <p className="mt-1 break-all text-xs text-slate-500">
                            ID: {benchmark.benchmarkId}
                        </p>
                    </div>

                    <span className={`font-semibold ${statusColor}`}>
                        {benchmark.status}
                    </span>

                </div>

                <div className="mt-4 flex flex-wrap gap-6 text-sm text-slate-400">

                    <span>
                        Iterations: {benchmark.iterations}
                    </span>

                    <span>
                        Warm-up runs: {benchmark.warmupRuns}
                    </span>

                    <span>
                        Warm-up failures: {benchmark.warmupFailures}
                    </span>

                    <span>
                        Duration: {
                        (benchmark.totalExecutionTime / 1000).toFixed(2)
                    }s
                    </span>

                </div>

            </div>

            <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">

                <MetricCard
                    title="Average Latency"
                    value={formatLatency(stats.average)}
                    description="Successful measured requests"
                    icon={Clock}
                />

                <MetricCard
                    title="P50 Latency"
                    value={formatLatency(stats.p50)}
                    description="Median response time"
                    icon={Timer}
                />

                <MetricCard
                    title="P95 Latency"
                    value={formatLatency(stats.p95)}
                    description="95th percentile"
                    icon={Gauge}
                    color="text-purple-400"
                />

                <MetricCard
                    title="P99 Latency"
                    value={formatLatency(stats.p99)}
                    description="99th percentile"
                    icon={TrendingUp}
                    color="text-amber-400"
                />

                <MetricCard
                    title="Success Rate"
                    value={`${stats.successRate.toFixed(2)}%`}
                    description="Successful HTTP executions"
                    icon={CheckCircle}
                    color="text-emerald-400"
                />

                <MetricCard
                    title="Failed Requests"
                    value={stats.failedRequests}
                    description="Unsuccessful executions"
                    icon={AlertTriangle}
                    color="text-red-400"
                />

                <MetricCard
                    title="Standard Deviation"
                    value={formatLatency(stats.standardDeviation)}
                    description="Latency variability"
                    icon={BarChart3}
                />

                <MetricCard
                    title="Measured Requests"
                    value={`${stats.measuredRequests}/${stats.totalRequests}`}
                    description="Successful requests with recorded latency"
                    icon={Activity}
                />

            </div>

            <div className="grid gap-4 sm:grid-cols-2">

                <div className="rounded-xl border border-slate-800 bg-slate-900 p-4">
                    <p className="text-sm text-slate-400">
                        Minimum Latency
                    </p>

                    <p className="mt-2 text-2xl font-bold text-emerald-400">
                        {formatLatency(stats.minimum)}
                    </p>
                </div>

                <div className="rounded-xl border border-slate-800 bg-slate-900 p-4">
                    <p className="text-sm text-slate-400">
                        Maximum Latency
                    </p>

                    <p className="mt-2 text-2xl font-bold text-amber-400">
                        {formatLatency(stats.maximum)}
                    </p>
                </div>

            </div>

            <div className="rounded-xl border border-slate-800 bg-slate-900 p-5">

                <h3 className="text-lg font-semibold text-white">
                    Request Execution Trend
                </h3>

                <p className="mt-1 text-sm text-slate-400">
                    Recorded latency for each successful iteration
                </p>

                {stats.measuredRequests === 0 ? (

                    <p className="py-12 text-center text-slate-400">
                        No successful latency measurements available.
                    </p>

                ) : (

                    <div className="mt-6 h-80 w-full">

                        <ResponsiveContainer width="100%" height="100%">

                            <LineChart data={chartData}>

                                <CartesianGrid
                                    strokeDasharray="3 3"
                                    stroke="#334155"
                                />

                                <XAxis
                                    dataKey="iteration"
                                    stroke="#94a3b8"
                                />

                                <YAxis
                                    stroke="#94a3b8"
                                    unit=" ms"
                                />

                                <Tooltip
                                    contentStyle={{
                                        backgroundColor: '#0f172a',
                                        border: '1px solid #334155',
                                        borderRadius: '8px'
                                    }}
                                />

                                <Line
                                    type="linear"
                                    dataKey="latency"
                                    name="Execution time (ms)"
                                    stroke="#22d3ee"
                                    strokeWidth={3}
                                    dot={{ r: 3 }}
                                    connectNulls={false}
                                />

                            </LineChart>

                        </ResponsiveContainer>

                    </div>

                )}

            </div>

            <div className="rounded-xl border border-slate-800 bg-slate-900 p-5">

                <h3 className="mb-4 text-lg font-semibold text-white">
                    Individual Request Samples
                </h3>

                <div className="overflow-x-auto">

                    <table className="w-full text-left text-sm">

                        <thead className="border-b border-slate-700 text-slate-400">

                        <tr>
                            <th className="p-3">Iteration</th>
                            <th className="p-3">Execution Time</th>
                            <th className="p-3">HTTP Status</th>
                            <th className="p-3">Result</th>
                            <th className="p-3">Trace</th>
                            <th className="p-3">Error</th>
                        </tr>

                        </thead>

                        <tbody>

                        {benchmark.samples.map(sample => (

                            <tr
                                key={sample.iteration}
                                className="border-b border-slate-800"
                            >

                                <td className="p-3">
                                    #{sample.iteration}
                                </td>

                                <td className="p-3">
                                    {formatLatency(sample.executionTime)}
                                </td>

                                <td className="p-3">
                                    {sample.responseStatus ?? 'N/A'}
                                </td>

                                <td className={`p-3 ${
                                    sample.successful
                                        ? 'text-emerald-400'
                                        : 'text-red-400'
                                }`}>
                                    {sample.successful
                                        ? 'SUCCESS'
                                        : 'FAILED'}
                                </td>

                                <td className="p-3">

                                    {sample.traceId ? (

                                        <Link
                                            to={`/traces/${sample.traceId}`}
                                            className="text-cyan-400 hover:underline"
                                        >
                                            View Trace
                                        </Link>

                                    ) : 'N/A'}

                                </td>

                                <td className="p-3 text-slate-400">
                                    {sample.errorMessage ?? '-'}
                                </td>

                            </tr>

                        ))}

                        </tbody>

                    </table>

                </div>

            </div>

        </div>
    );
}