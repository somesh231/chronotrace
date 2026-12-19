import {
    useEffect,
    useState
} from 'react';

import axios from 'axios';

import {
    Activity,
    Clock,
    Gauge,
    AlertCircle,
    Timer,
    TrendingUp,
    RefreshCw
} from 'lucide-react';

import MetricCard from '../components/MetricCard';
import PerformanceChart from '../components/PerformanceChart';

import {
    getPerformanceSummary,
    getPerformanceTrend
} from '../services/api';

import type {
    PerformanceSummary,
    PerformanceTrend
} from '../types/analytics';

export default function Dashboard() {

    const [summary, setSummary] =
        useState<PerformanceSummary | null>(null);

    const [trend, setTrend] =
        useState<PerformanceTrend[]>([]);

    const [hours, setHours] =
        useState<number>(24);

    const [loading, setLoading] =
        useState<boolean>(true);

    const [error, setError] =
        useState<string | null>(null);

    const [lastUpdated, setLastUpdated] =
        useState<Date | null>(null);

    const [refreshKey, setRefreshKey] =
        useState<number>(0);

    useEffect(() => {

        const controller = new AbortController();

        const fetchDashboardData = async () => {

            try {

                setLoading(true);
                setError(null);

                const [summaryData, trendData] =
                    await Promise.all([

                        getPerformanceSummary(
                            hours,
                            controller.signal
                        ),

                        getPerformanceTrend(
                            hours,
                            controller.signal
                        )

                    ]);

                if (controller.signal.aborted) {
                    return;
                }

                setSummary(summaryData);
                setTrend(trendData);
                setLastUpdated(new Date());

            } catch (err) {

                if (
                    controller.signal.aborted ||
                    axios.isCancel(err)
                ) {
                    return;
                }

                if (axios.isAxiosError(err)) {

                    const status = err.response?.status;

                    setError(
                        status
                            ? `Backend returned HTTP ${status}.`
                            : 'Unable to connect to the backend.'
                    );

                } else {

                    setError(
                        'Unable to load dashboard data.'
                    );

                }

                console.error(err);

            } finally {

                if (!controller.signal.aborted) {
                    setLoading(false);
                }

            }

        };

        void fetchDashboardData();

        return () => controller.abort();

    }, [hours, refreshKey]);

    const formatMs = (value: number) =>
        `${value.toFixed(2)} ms`;

    return (

        <div className="space-y-6">

            <div className="
                flex flex-wrap
                items-center justify-between
                gap-4
            ">

                <div>

                    <h1 className="
                        text-3xl font-bold text-white
                    ">
                        Performance Overview
                    </h1>

                    <p className="
                        text-slate-400 mt-1
                    ">
                        Monitor application latency,
                        errors and request performance.
                    </p>

                </div>

                <div className="
                    flex items-center gap-3
                ">

                    <select
                        value={hours}
                        onChange={(event) =>
                            setHours(
                                Number(event.target.value)
                            )
                        }
                        className="
                            bg-slate-900
                            border border-slate-700
                            text-slate-200
                            rounded-lg px-4 py-2
                            outline-none
                        "
                    >

                        <option value={1}>
                            Last 1 hour
                        </option>

                        <option value={6}>
                            Last 6 hours
                        </option>

                        <option value={24}>
                            Last 24 hours
                        </option>

                        <option value={48}>
                            Last 2 days
                        </option>

                        <option value={168}>
                            Last 7 days
                        </option>

                    </select>

                    <button
                        onClick={() =>
                            setRefreshKey(
                                previous => previous + 1
                            )
                        }
                        disabled={loading}
                        className="
                            flex items-center gap-2
                            bg-cyan-600 hover:bg-cyan-500
                            disabled:opacity-50
                            text-white rounded-lg
                            px-4 py-2
                        "
                    >

                        <RefreshCw
                            size={17}
                            className={
                                loading ? 'animate-spin' : ''
                            }
                        />

                        Refresh

                    </button>

                </div>

            </div>

            {lastUpdated && !loading && !error && (

                <p className="text-xs text-slate-500">

                    Last updated: {
                    lastUpdated.toLocaleString()
                }

                </p>

            )}

            {loading ? (

                <div className="
                    flex flex-col items-center
                    justify-center py-24 gap-4
                ">

                    <RefreshCw
                        size={32}
                        className="
                            animate-spin text-cyan-400
                        "
                    />

                    <p className="text-slate-400">
                        Loading performance metrics...
                    </p>

                </div>

            ) : error ? (

                <div className="
                    bg-red-500/10
                    border border-red-500/30
                    rounded-xl p-5
                ">

                    <div className="
                        flex items-center gap-2
                        text-red-400
                    ">

                        <AlertCircle size={20} />

                        <h2 className="font-semibold">
                            Dashboard Error
                        </h2>

                    </div>

                    <p className="
                        text-red-300 mt-2 text-sm
                    ">
                        {error}
                    </p>

                    <p className="
                        text-slate-400 mt-2 text-sm
                    ">
                        Verify Spring Boot is running
                        on port 8080 and the analytics
                        APIs are working.
                    </p>

                </div>

            ) : summary ? (

                <>

                    <div className="
                        grid grid-cols-1
                        sm:grid-cols-2
                        xl:grid-cols-3
                        gap-5
                    ">

                        <MetricCard
                            title="Total Requests"
                            value={
                                summary.totalRequests
                                    .toLocaleString()
                            }
                            description="Recorded HTTP requests"
                            icon={Activity}
                        />

                        <MetricCard
                            title="Average Response Time"
                            value={
                                formatMs(
                                    summary.averageResponseTime
                                )
                            }
                            description="Average HTTP request latency"
                            icon={Clock}
                            color="text-emerald-400"
                        />

                        <MetricCard
                            title="P95 Latency"
                            value={formatMs(summary.p95)}
                            description="95th percentile response time"
                            icon={Gauge}
                            color="text-amber-400"
                        />

                        <MetricCard
                            title="P99 Latency"
                            value={formatMs(summary.p99)}
                            description="99th percentile response time"
                            icon={TrendingUp}
                            color="text-purple-400"
                        />

                        <MetricCard
                            title="Error Rate"
                            value={
                                `${summary.errorRate.toFixed(2)}%`
                            }
                            description={
                                `${summary.failedRequests} failed requests`
                            }
                            icon={AlertCircle}
                            color="text-red-400"
                        />

                        <MetricCard
                            title="Slow Requests"
                            value={summary.slowRequests}
                            description={
                                `${summary.slowRequestRate.toFixed(2)}% of recorded requests`
                            }
                            icon={Timer}
                            color="text-orange-400"
                        />

                    </div>

                    <PerformanceChart data={trend} />

                    <div className="
                        grid grid-cols-1
                        md:grid-cols-3 gap-5
                    ">

                        <MetricCard
                            title="Minimum Latency"
                            value={
                                formatMs(
                                    summary.minResponseTime
                                )
                            }
                            description="Fastest recorded request"
                            icon={Clock}
                            color="text-emerald-400"
                        />

                        <MetricCard
                            title="Median Latency"
                            value={formatMs(summary.p50)}
                            description="50th percentile latency"
                            icon={Gauge}
                        />

                        <MetricCard
                            title="Maximum Latency"
                            value={
                                formatMs(
                                    summary.maxResponseTime
                                )
                            }
                            description="Slowest recorded request"
                            icon={Timer}
                            color="text-red-400"
                        />

                    </div>

                </>

            ) : null}

        </div>

    );
}