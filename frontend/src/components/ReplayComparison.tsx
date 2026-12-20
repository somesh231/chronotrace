import {
    BarChart,
    Bar,
    XAxis,
    YAxis,
    CartesianGrid,
    Tooltip,
    ResponsiveContainer,
    Cell
} from 'recharts';

import {
    Clock,
    Timer,
    TrendingUp,
    Activity
} from 'lucide-react';

import { Link } from 'react-router-dom';

import MetricCard from './MetricCard';
import MethodComparison from './MethodComparison';

import type { ReplayHistory } from '../types/replay';

interface ReplayComparisonProps {
    replay: ReplayHistory;
}

export default function ReplayComparison({
                                             replay
                                         }: ReplayComparisonProps) {

    const hasComparison =
        replay.replayExecutionTime != null;

    const difference = replay.timeDifference;

    const improvement = replay.improvementPercentage;

    const color =
        difference == null
            ? 'text-slate-400'
            : difference > 0
                ? 'text-emerald-400'
                : difference < 0
                    ? 'text-red-400'
                    : 'text-slate-400';

    const chartData = hasComparison
        ? [
            {
                name: 'Original',
                duration: replay.originalExecutionTime,
                color: '#f59e0b'
            },
            {
                name: 'Replay',
                duration: replay.replayExecutionTime,
                color:
                    difference != null && difference > 0
                        ? '#10b981'
                        : difference != null && difference < 0
                            ? '#ef4444'
                            : '#38bdf8'
            }
        ]
        : [];

    return (

        <div className="space-y-6">

            {/* Replay Result Header */}

            <div className="
                flex flex-wrap items-center
                justify-between gap-3
            ">

                <div>

                    <h2 className="
                        text-xl font-semibold text-white
                    ">
                        Replay Result
                    </h2>

                    <p className="text-slate-400 text-sm mt-1">
                        {replay.requestMethod}{' '}
                        {replay.requestUri}
                    </p>

                </div>

                <span className={`
                    px-3 py-2 rounded-lg
                    bg-slate-800 text-sm
                    ${
                    replay.result === 'IMPROVED'
                        ? 'text-emerald-400'
                        : replay.result === 'REGRESSED'
                            ? 'text-red-400'
                            : 'text-amber-400'
                }
                `}>

                    {replay.result.replace(/_/g, ' ')}

                </span>

            </div>

            {/* Performance Metric Cards */}

            <div className="
                grid grid-cols-1 sm:grid-cols-2
                xl:grid-cols-4 gap-4
            ">

                <MetricCard
                    title="Original Latency"
                    value={`${replay.originalExecutionTime} ms`}
                    description="Original server execution"
                    icon={Clock}
                    color="text-amber-400"
                />

                <MetricCard
                    title="Replay Latency"
                    value={
                        replay.replayExecutionTime != null
                            ? `${replay.replayExecutionTime} ms`
                            : 'N/A'
                    }
                    description="Replay server execution"
                    icon={Timer}
                    color="text-cyan-400"
                />

                <MetricCard
                    title="Time Saved"
                    value={
                        difference != null
                            ? `${difference} ms`
                            : 'N/A'
                    }
                    description="Original minus replay"
                    icon={Activity}
                    color={color}
                />

                <MetricCard
                    title="Improvement"
                    value={
                        improvement != null
                            ? `${improvement.toFixed(2)}%`
                            : 'N/A'
                    }
                    description="Observed latency change"
                    icon={TrendingUp}
                    color={color}
                />

            </div>

            {/* Replay Error Message */}

            {replay.errorMessage && (

                <div className="
                    bg-amber-500/10
                    border border-amber-500/30
                    text-amber-400
                    rounded-xl p-4
                ">

                    {replay.errorMessage}

                </div>

            )}

            {/* Original vs Replay Performance Chart */}

            {hasComparison && (

                <div className="
                    bg-slate-900 border
                    border-slate-800
                    rounded-xl p-6
                ">

                    <h3 className="
                        text-lg font-semibold
                        text-white mb-6
                    ">
                        Original vs Replay
                    </h3>

                    <div className="h-72 w-full">

                        <ResponsiveContainer
                            width="100%"
                            height="100%"
                        >

                            <BarChart data={chartData}>

                                <CartesianGrid
                                    stroke="#1e293b"
                                    strokeDasharray="3 3"
                                />

                                <XAxis
                                    dataKey="name"
                                    stroke="#94a3b8"
                                />

                                <YAxis
                                    stroke="#94a3b8"
                                    tickFormatter={
                                        value => `${value} ms`
                                    }
                                />

                                <Tooltip
                                    contentStyle={{
                                        backgroundColor: '#0f172a',
                                        border: '1px solid #334155',
                                        borderRadius: '8px'
                                    }}
                                    labelStyle={{
                                        color: '#e2e8f0'
                                    }}
                                    itemStyle={{
                                        color: '#e2e8f0'
                                    }}
                                />

                                <Bar
                                    dataKey="duration"
                                    name="Execution time (ms)"
                                    radius={[6, 6, 0, 0]}
                                    maxBarSize={100}
                                >

                                    {chartData.map(entry => (

                                        <Cell
                                            key={entry.name}
                                            fill={entry.color}
                                        />

                                    ))}

                                </Bar>

                            </BarChart>

                        </ResponsiveContainer>

                    </div>

                    <p className="
                        text-xs text-slate-500 mt-4
                    ">
                        A single replay does not establish
                        a statistically significant
                        performance improvement.
                    </p>

                </div>

            )}

            {/* Original and Replayed Request Details */}

            <div className="
                grid grid-cols-1 md:grid-cols-2 gap-4
            ">

                {/* Original Request */}

                <div className="
                    bg-slate-900 border
                    border-slate-800 rounded-xl p-5
                ">

                    <h3 className="
                        font-semibold text-amber-400
                    ">
                        Original Request
                    </h3>

                    <p className="text-sm text-slate-400 mt-3">

                        HTTP Status:{' '}

                        <span className={
                                  replay.originalStatus >= 400
                                      ? 'text-red-400'
                                      : 'text-emerald-400'
                              }>
                            {replay.originalStatus}
                        </span>

                    </p>

                    <p className="text-sm text-slate-400 mt-2">

                        Execution Time:{' '}

                        <span className="text-white">
                            {replay.originalExecutionTime} ms
                        </span>

                    </p>

                    <p className="text-xs text-slate-500 mt-3">
                        Trace ID
                    </p>

                    <p className="
                        text-xs text-slate-300
                        break-all mt-1
                    ">
                        {replay.originalTraceId}
                    </p>

                    <Link
                        to={`/traces/${replay.originalTraceId}`}
                        className="
                            inline-block mt-4
                            text-cyan-400 text-sm
                            hover:underline
                        "
                    >
                        View Original Trace
                    </Link>

                </div>

                {/* Replayed Request */}

                <div className="
                    bg-slate-900 border
                    border-slate-800 rounded-xl p-5
                ">

                    <h3 className="
                        font-semibold text-cyan-400
                    ">
                        Replayed Request
                    </h3>

                    <p className="text-sm text-slate-400 mt-3">

                        HTTP Status:{' '}

                        <span className={
                                  replay.replayStatus == null
                                      ? 'text-slate-400'
                                      : replay.replayStatus >= 400
                                          ? 'text-red-400'
                                          : 'text-emerald-400'
                              }>
                            {replay.replayStatus ?? 'N/A'}
                        </span>

                    </p>

                    <p className="text-sm text-slate-400 mt-2">

                        Execution Time:{' '}

                        <span className="text-white">

                            {replay.replayExecutionTime != null
                                ? `${replay.replayExecutionTime} ms`
                                : 'N/A'}

                        </span>

                    </p>

                    <p className="text-sm text-slate-400 mt-2">

                        Client Round Trip:{' '}

                        <span className="text-white">

                            {replay.clientExecutionTime != null
                                ? `${replay.clientExecutionTime} ms`
                                : 'N/A'}

                        </span>

                    </p>

                    <p className="text-xs text-slate-500 mt-3">
                        Trace ID
                    </p>

                    <p className="
                        text-xs text-slate-300
                        break-all mt-1
                    ">
                        {replay.replayTraceId ?? 'Unavailable'}
                    </p>

                    {replay.replayTraceId && (

                        <Link
                            to={`/traces/${replay.replayTraceId}`}
                            className="
                                inline-block mt-4
                                text-cyan-400 text-sm
                                hover:underline
                            "
                        >
                            View Replayed Trace
                        </Link>

                    )}

                </div>

            </div>

            {/* Phase 8.5: Method-Level Performance Comparison */}

            {replay.replayTraceId &&
                replay.replayExecutionTime != null && (

                    <MethodComparison

                        key={
                            `${replay.originalTraceId}-${replay.replayTraceId}`
                        }

                        originalTraceId={
                            replay.originalTraceId
                        }

                        replayTraceId={
                            replay.replayTraceId
                        }

                    />

                )
            }

        </div>

    );
}