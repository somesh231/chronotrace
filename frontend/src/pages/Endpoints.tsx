import {
    useCallback,
    useState
} from 'react';

import {
    Network,
    Activity,
    Clock,
    AlertCircle,
    RefreshCw
} from 'lucide-react';

import {
    BarChart,
    Bar,
    XAxis,
    YAxis,
    CartesianGrid,
    Tooltip,
    ResponsiveContainer
} from 'recharts';

import MetricCard from '../components/MetricCard';

import { usePolling } from '../hooks/usePolling';

import { getEndpointPerformance } from '../services/api';

export default function Endpoints() {

    const [hours, setHours] = useState(24);

    const [search, setSearch] = useState('');

    const [sort, setSort] = useState('p95');

    const fetchEndpoints = useCallback(
        (signal: AbortSignal) =>
            getEndpointPerformance(hours, signal),
        [hours]
    );

    const {
        data,
        loading,
        error,
        lastUpdated,
        refresh
    } = usePolling(fetchEndpoints, 10000);

    const endpoints = data ?? [];

    const filteredEndpoints = endpoints
        .filter(endpoint =>
            `${endpoint.requestMethod} ${endpoint.requestUri}`
                .toLowerCase()
                .includes(search.toLowerCase())
        )
        .sort((a, b) => {

            if (sort === 'requests') {
                return b.totalRequests - a.totalRequests;
            }

            if (sort === 'errors') {
                return b.errorRate - a.errorRate;
            }

            if (sort === 'average') {
                return b.averageResponseTime -
                    a.averageResponseTime;
            }

            return b.p95 - a.p95;

        });

    const totalRequests = endpoints.reduce(
        (sum, endpoint) =>
            sum + endpoint.totalRequests,
        0
    );

    const failedRequests = endpoints.reduce(
        (sum, endpoint) =>
            sum + endpoint.failedRequests,
        0
    );

    const slowestEndpoint = [...endpoints]
        .sort((a, b) => b.p95 - a.p95)[0];

    const chartData = [...endpoints]
        .sort((a, b) => b.p95 - a.p95)
        .slice(0, 10)
        .map(endpoint => ({

            endpoint:
                `${endpoint.requestMethod} ${endpoint.requestUri}`,

            average: Number(
                endpoint.averageResponseTime.toFixed(2)
            ),

            p95: Number(endpoint.p95.toFixed(2))

        }));

    return (

        <div className="space-y-6">

            <div className="
                flex flex-wrap items-center
                justify-between gap-4
            ">

                <div>

                    <h1 className="text-3xl font-bold text-white">
                        Endpoint Analytics
                    </h1>

                    <p className="text-slate-400 mt-1">
                        Compare performance across HTTP endpoints.
                    </p>

                </div>

                <div className="flex gap-3">

                    <select
                        value={hours}
                        onChange={event =>
                            setHours(Number(event.target.value))
                        }
                        className="
                            bg-slate-900 border border-slate-700
                            rounded-lg px-4 py-2
                        "
                    >
                        <option value={1}>Last 1 hour</option>
                        <option value={6}>Last 6 hours</option>
                        <option value={24}>Last 24 hours</option>
                        <option value={168}>Last 7 days</option>
                    </select>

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
                    {' · '}Auto-refresh every 10 seconds
                </p>
            )}

            {error && (
                <div className="
                    bg-red-500/10 border border-red-500/30
                    rounded-xl p-4 text-red-400
                ">
                    {error}
                </div>
            )}

            {loading ? (

                <p className="py-20 text-center text-slate-400">
                    Loading endpoint analytics...
                </p>

            ) : data !== null && (

                <>

                    <div className="
                        grid grid-cols-1 sm:grid-cols-2
                        xl:grid-cols-4 gap-4
                    ">

                        <MetricCard
                            title="Total Endpoints"
                            value={endpoints.length}
                            description="Unique method and URI combinations"
                            icon={Network}
                        />

                        <MetricCard
                            title="Total Requests"
                            value={totalRequests}
                            description="Requests in selected time range"
                            icon={Activity}
                        />

                        <MetricCard
                            title="Highest P95"
                            value={
                                slowestEndpoint
                                    ? `${slowestEndpoint.p95.toFixed(2)} ms`
                                    : 'N/A'
                            }
                            description={
                                slowestEndpoint?.requestUri
                                ?? 'No endpoint data'
                            }
                            icon={Clock}
                            color="text-amber-400"
                        />

                        <MetricCard
                            title="Failed Requests"
                            value={failedRequests}
                            description="Recorded failed HTTP requests"
                            icon={AlertCircle}
                            color="text-red-400"
                        />

                    </div>

                    <div className="
                        bg-slate-900 border border-slate-800
                        rounded-xl p-5
                    ">

                        <h2 className="text-lg font-semibold text-white">
                            Endpoint Latency Comparison
                        </h2>

                        <p className="text-sm text-slate-500 mb-6">
                            Top 10 endpoints ranked by P95 latency
                        </p>

                        {chartData.length === 0 ? (

                            <p className="py-10 text-center text-slate-500">
                                No endpoint data available.
                            </p>

                        ) : (

                            <div style={{
                                height: Math.max(
                                    280,
                                    chartData.length * 65
                                )
                            }}>

                                <ResponsiveContainer
                                    width="100%"
                                    height="100%"
                                >

                                    <BarChart
                                        data={chartData}
                                        layout="vertical"
                                    >

                                        <CartesianGrid
                                            stroke="#1e293b"
                                            strokeDasharray="3 3"
                                        />

                                        <XAxis
                                            type="number"
                                            stroke="#94a3b8"
                                            tickFormatter={v => `${v} ms`}
                                        />

                                        <YAxis
                                            type="category"
                                            dataKey="endpoint"
                                            width={190}
                                            stroke="#94a3b8"
                                            tick={{ fontSize: 11 }}
                                        />

                                        <Tooltip
                                            contentStyle={{
                                                backgroundColor: '#0f172a',
                                                border: '1px solid #334155'
                                            }}
                                        />

                                        <Bar
                                            dataKey="average"
                                            name="Average latency"
                                            fill="#34d399"
                                            radius={[0, 4, 4, 0]}
                                        />

                                        <Bar
                                            dataKey="p95"
                                            name="P95 latency"
                                            fill="#38bdf8"
                                            radius={[0, 4, 4, 0]}
                                        />

                                    </BarChart>

                                </ResponsiveContainer>

                            </div>

                        )}

                    </div>

                    <div className="
                        bg-slate-900 border border-slate-800
                        rounded-xl overflow-hidden
                    ">

                        <div className="
                            flex flex-wrap gap-3
                            justify-between p-5
                        ">

                            <input
                                value={search}
                                onChange={event =>
                                    setSearch(event.target.value)
                                }
                                placeholder="Search endpoints..."
                                className="
                                    bg-slate-950 border border-slate-700
                                    rounded-lg px-4 py-2 text-sm
                                "
                            />

                            <select
                                value={sort}
                                onChange={event =>
                                    setSort(event.target.value)
                                }
                                className="
                                    bg-slate-950 border border-slate-700
                                    rounded-lg px-4 py-2 text-sm
                                "
                            >
                                <option value="p95">Highest P95</option>
                                <option value="average">Highest average</option>
                                <option value="requests">Most requests</option>
                                <option value="errors">Highest error rate</option>
                            </select>

                        </div>

                        <div className="overflow-x-auto">

                            <table className="
                                w-full text-sm text-left whitespace-nowrap
                            ">

                                <thead className="bg-slate-950 text-slate-400">

                                <tr>
                                    {[
                                        'Method',
                                        'Endpoint',
                                        'Requests',
                                        'Average',
                                        'P95',
                                        'Maximum',
                                        'Slow',
                                        'Error Rate'
                                    ].map(header => (
                                        <th
                                            key={header}
                                            className="px-5 py-4"
                                        >
                                            {header}
                                        </th>
                                    ))}
                                </tr>

                                </thead>

                                <tbody>

                                {filteredEndpoints.map(endpoint => (

                                    <tr
                                        key={
                                            `${endpoint.requestMethod}-${endpoint.requestUri}`
                                        }
                                        className="
                                                border-t border-slate-800
                                                hover:bg-slate-800/40
                                            "
                                    >

                                        <td className="px-5 py-4 text-cyan-400">
                                            {endpoint.requestMethod}
                                        </td>

                                        <td className="px-5 py-4">
                                            {endpoint.requestUri}
                                        </td>

                                        <td className="px-5 py-4">
                                            {endpoint.totalRequests}
                                        </td>

                                        <td className="px-5 py-4">
                                            {endpoint.averageResponseTime.toFixed(2)} ms
                                        </td>

                                        <td className={`
                                                px-5 py-4
                                                ${endpoint.p95 > 500
                                            ? 'text-amber-400'
                                            : 'text-emerald-400'}
                                            `}>
                                            {endpoint.p95.toFixed(2)} ms
                                        </td>

                                        <td className="px-5 py-4">
                                            {endpoint.maxResponseTime} ms
                                        </td>

                                        <td className="px-5 py-4">
                                            {endpoint.slowRequests}
                                        </td>

                                        <td className={`
                                                px-5 py-4
                                                ${endpoint.errorRate > 0
                                            ? 'text-red-400'
                                            : 'text-emerald-400'}
                                            `}>
                                            {endpoint.errorRate.toFixed(2)}%
                                        </td>

                                    </tr>

                                ))}

                                {filteredEndpoints.length === 0 && (
                                    <tr>
                                        <td
                                            colSpan={8}
                                            className="
                                                    py-10 text-center
                                                    text-slate-500
                                                "
                                        >
                                            No matching endpoints.
                                        </td>
                                    </tr>
                                )}

                                </tbody>

                            </table>

                        </div>

                    </div>

                </>

            )}

        </div>

    );
}