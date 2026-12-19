import { useState } from 'react';

import {
    Activity,
    Database,
    Layers,
    CheckCircle,
    XCircle,
    AlertTriangle,
    RefreshCw,
    Package
} from 'lucide-react';

import MetricCard from '../components/MetricCard';

import { usePolling } from '../hooks/usePolling';

import { getQueueStats } from '../services/api';

export default function QueueMonitor() {

    const [autoRefresh, setAutoRefresh] = useState(true);

    const {
        data: stats,
        loading,
        error,
        lastUpdated,
        refresh
    } = usePolling(
        getQueueStats,
        autoRefresh ? 5000 : 0
    );

    const utilization =
        stats && stats.queueCapacity > 0
            ? stats.queueSize / stats.queueCapacity * 100
            : 0;

    const processingRate =
        stats && stats.submittedEvents > 0
            ? stats.processedEvents /
            stats.submittedEvents * 100
            : 0;

    const outstandingEvents = stats
        ? Math.max(
            0,
            stats.submittedEvents -
            stats.processedEvents -
            stats.failedEvents
        )
        : 0;

    const queueColor =
        utilization >= 80
            ? 'bg-red-500'
            : utilization >= 50
                ? 'bg-amber-500'
                : 'bg-emerald-500';

    return (

        <div className="space-y-6">

            <div className="
                flex flex-wrap justify-between
                items-center gap-4
            ">

                <div>

                    <h1 className="text-3xl font-bold text-white">
                        Queue Monitor
                    </h1>

                    <p className="text-slate-400 mt-1">
                        Monitor asynchronous trace persistence.
                    </p>

                </div>

                <div className="flex items-center gap-4">

                    <label className="
                        flex items-center gap-2
                        text-sm text-slate-300
                    ">

                        <input
                            type="checkbox"
                            checked={autoRefresh}
                            onChange={event =>
                                setAutoRefresh(event.target.checked)
                            }
                            className="accent-cyan-500"
                        />

                        Auto-refresh

                    </label>

                    <button
                        onClick={refresh}
                        disabled={loading}
                        className="
                            flex items-center gap-2
                            bg-cyan-600 rounded-lg px-4 py-2
                            text-white disabled:opacity-50
                        "
                    >
                        <RefreshCw
                            size={17}
                            className={loading ? 'animate-spin' : ''}
                        />
                        Refresh
                    </button>

                </div>

            </div>

            {lastUpdated && !loading && !error && (
                <p className="text-xs text-slate-500">
                    Last updated: {lastUpdated.toLocaleTimeString()}
                    {' · '}
                    {autoRefresh
                        ? 'Auto-refresh every 5 seconds'
                        : 'Automatic refresh disabled'}
                </p>
            )}

            {error && (
                <div className="
                    bg-red-500/10 border border-red-500/30
                    rounded-xl p-4 text-red-400
                ">
                    Unable to retrieve current queue statistics.
                    {' '}{error}
                </div>
            )}

            {loading ? (

                <p className="py-20 text-center text-slate-400">
                    Loading queue statistics...
                </p>

            ) : stats && (

                <>

                    <div className="
                        bg-slate-900 border border-slate-800
                        rounded-xl p-5
                        flex items-center justify-between
                    ">

                        <div className="flex items-center gap-3">

                            <Activity
                                size={25}
                                className={
                                    stats.running && !error
                                        ? 'text-emerald-400'
                                        : 'text-slate-400'
                                }
                            />

                            <div>

                                <h2 className="font-semibold text-white">
                                    Trace Worker
                                </h2>

                                <p className="text-sm text-slate-500">
                                    Background persistence service
                                </p>

                            </div>

                        </div>

                        <span className={`
                            px-3 py-1 rounded-full text-sm
                            ${error
                            ? 'bg-slate-800 text-slate-400'
                            : stats.running
                                ? 'bg-emerald-500/10 text-emerald-400'
                                : 'bg-red-500/10 text-red-400'}
                        `}>
                            {error
                                ? 'Status unknown'
                                : stats.running
                                    ? 'Running enabled'
                                    : 'Stopped'}
                        </span>

                    </div>

                    <div className="
                        grid grid-cols-1 sm:grid-cols-2
                        xl:grid-cols-3 gap-5
                    ">

                        <MetricCard
                            title="Submitted Events"
                            value={stats.submittedEvents.toLocaleString()}
                            description="Events accepted into the queue"
                            icon={Activity}
                        />

                        <MetricCard
                            title="Processed Events"
                            value={stats.processedEvents.toLocaleString()}
                            description="Successfully persisted events"
                            icon={CheckCircle}
                            color="text-emerald-400"
                        />

                        <MetricCard
                            title="Dropped Events"
                            value={stats.droppedEvents.toLocaleString()}
                            description="Events rejected by the queue"
                            icon={XCircle}
                            color="text-red-400"
                        />

                        <MetricCard
                            title="Failed Events"
                            value={stats.failedEvents.toLocaleString()}
                            description="Events that failed during persistence"
                            icon={AlertTriangle}
                            color="text-red-400"
                        />

                        <MetricCard
                            title="Queue Size"
                            value={stats.queueSize}
                            description="Events currently waiting in memory"
                            icon={Layers}
                        />

                        <MetricCard
                            title="Batch Size"
                            value={stats.batchSize}
                            description="Maximum events per persistence batch"
                            icon={Package}
                            color="text-purple-400"
                        />

                        <MetricCard
                            title="Outstanding Events"
                            value={outstandingEvents}
                            description="Estimated queued and in-flight events"
                            icon={Database}
                            color="text-amber-400"
                        />

                        <MetricCard
                            title="Processed Share"
                            value={
                                stats.submittedEvents > 0
                                    ? `${processingRate.toFixed(2)}%`
                                    : 'N/A'
                            }
                            description="Processed events divided by accepted events"
                            icon={CheckCircle}
                            color="text-emerald-400"
                        />

                        <MetricCard
                            title="Remaining Capacity"
                            value={stats.remainingCapacity.toLocaleString()}
                            description="Available queue slots"
                            icon={Layers}
                        />

                    </div>

                    <div className="
                        bg-slate-900 border border-slate-800
                        rounded-xl p-6
                    ">

                        <div className="
                            flex justify-between items-center mb-5
                        ">

                            <div>

                                <h2 className="text-lg font-semibold text-white">
                                    Queue Utilization
                                </h2>

                                <p className="text-sm text-slate-500">
                                    Current memory queue occupancy
                                </p>

                            </div>

                            <span className="text-2xl font-bold">
                                {utilization.toFixed(2)}%
                            </span>

                        </div>

                        <div className="
                            h-5 bg-slate-800
                            rounded-full overflow-hidden
                        ">

                            <div
                                className={`
                                    h-full rounded-full
                                    transition-all duration-500
                                    ${queueColor}
                                `}
                                style={{
                                    width: `${Math.min(100, utilization)}%`
                                }}
                            />

                        </div>

                        <div className="
                            flex justify-between
                            text-sm text-slate-400 mt-3
                        ">

                            <span>
                                {stats.queueSize.toLocaleString()} queued
                            </span>

                            <span>
                                {stats.queueCapacity.toLocaleString()} capacity
                            </span>

                        </div>

                    </div>

                    {(
                        stats.droppedEvents > 0 ||
                        stats.failedEvents > 0 ||
                        utilization >= 80
                    ) && (

                        <div className="
                            bg-amber-500/10 border border-amber-500/30
                            rounded-xl p-5
                        ">

                            <div className="
                                flex items-center gap-2
                                text-amber-400 font-semibold
                            ">
                                <AlertTriangle size={20} />
                                Queue Warning
                            </div>

                            <p className="text-sm text-slate-300 mt-3">

                                High queue utilization or historical event
                                failures have been detected. Investigate
                                database performance, incoming traffic
                                and worker logs.

                            </p>

                        </div>

                    )}

                </>

            )}

        </div>

    );
}