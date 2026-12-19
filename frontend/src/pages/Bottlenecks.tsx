import {
    useCallback,
    useState
} from 'react';

import {
    Gauge,
    Clock,
    Activity,
    AlertTriangle,
    RefreshCw
} from 'lucide-react';

import MetricCard from '../components/MetricCard';

import { usePolling } from '../hooks/usePolling';

import { getMethodBottlenecks } from '../services/api';

export default function Bottlenecks() {

    const [hours, setHours] = useState(24);

    const [search, setSearch] = useState('');

    const [sort, setSort] = useState('exclusive');

    const fetchBottlenecks = useCallback(
        (signal: AbortSignal) =>
            getMethodBottlenecks(hours, signal),
        [hours]
    );

    const {
        data,
        loading,
        error,
        lastUpdated,
        refresh
    } = usePolling(fetchBottlenecks, 10000);

    const methods = data ?? [];

    const sortedMethods = methods
        .filter(method =>
            `${method.className}.${method.methodName}`
                .toLowerCase()
                .includes(search.toLowerCase())
        )
        .sort((a, b) => {

            if (sort === 'average') {
                return b.averageExecutionTime -
                    a.averageExecutionTime;
            }

            if (sort === 'total') {
                return b.totalExclusiveTime -
                    a.totalExclusiveTime;
            }

            if (sort === 'invocations') {
                return b.invocationCount -
                    a.invocationCount;
            }

            return b.averageExclusiveTime -
                a.averageExclusiveTime;

        });

    const topMethods = [...methods]
        .sort((a, b) =>
            b.averageExclusiveTime -
            a.averageExclusiveTime
        )
        .slice(0, 5);

    const topBottleneck = topMethods[0];

    const maxExclusiveTime = Math.max(
        1,
        ...topMethods.map(
            method => method.averageExclusiveTime
        )
    );

    const totalInvocations = methods.reduce(
        (sum, method) =>
            sum + method.invocationCount,
        0
    );

    const failedInvocations = methods.reduce(
        (sum, method) =>
            sum + method.failedInvocations,
        0
    );

    return (

        <div className="space-y-6">

            <div className="
                flex flex-wrap items-center
                justify-between gap-4
            ">

                <div>

                    <h1 className="text-3xl font-bold text-white">
                        Method Bottlenecks
                    </h1>

                    <p className="text-slate-400 mt-1">
                        Identify expensive methods across recorded requests.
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
                    Loading method analytics...
                </p>

            ) : data !== null && (

                <>

                    <div className="
                        grid grid-cols-1 sm:grid-cols-2
                        xl:grid-cols-4 gap-4
                    ">

                        <MetricCard
                            title="Monitored Methods"
                            value={methods.length}
                            description="Method groups in analytics response"
                            icon={Gauge}
                        />

                        <MetricCard
                            title="Method Invocations"
                            value={totalInvocations}
                            description="Captured method executions"
                            icon={Activity}
                        />

                        <MetricCard
                            title="Highest Exclusive Time"
                            value={
                                topBottleneck
                                    ? `${topBottleneck.averageExclusiveTime.toFixed(2)} ms`
                                    : 'N/A'
                            }
                            description={
                                topBottleneck?.methodName
                                ?? 'No method data'
                            }
                            icon={Clock}
                            color="text-amber-400"
                        />

                        <MetricCard
                            title="Failed Invocations"
                            value={failedInvocations}
                            description="Method executions marked failed"
                            icon={AlertTriangle}
                            color="text-red-400"
                        />

                    </div>

                    <div className="
                        bg-slate-900 border border-slate-800
                        rounded-xl p-6
                    ">

                        <h2 className="text-lg font-semibold text-white">
                            Top Method Bottlenecks
                        </h2>

                        <p className="text-sm text-slate-500 mt-1 mb-6">
                            Ranked by average exclusive execution time
                        </p>

                        <div className="space-y-5">

                            {topMethods.map((method, index) => (

                                <div
                                    key={`${method.className}.${method.methodName}`}
                                >

                                    <div className="
                                        flex justify-between gap-3
                                        mb-2 text-sm
                                    ">

                                        <span className="text-slate-300 break-all">

                                            {index + 1}.{' '}

                                            {method.className.split('.').pop()}

                                            .{method.methodName}()

                                        </span>

                                        <span className="
                                            text-amber-400 whitespace-nowrap
                                        ">
                                            {method.averageExclusiveTime.toFixed(2)} ms
                                        </span>

                                    </div>

                                    <div className="
                                        h-3 bg-slate-800 rounded-full
                                        overflow-hidden
                                    ">

                                        <div
                                            className="
                                                h-full bg-amber-500
                                                rounded-full transition-all
                                            "
                                            style={{
                                                width:
                                                    `${method.averageExclusiveTime /
                                                    maxExclusiveTime * 100}%`
                                            }}
                                        />

                                    </div>

                                </div>

                            ))}

                            {topMethods.length === 0 && (
                                <p className="text-slate-500">
                                    No method data available.
                                </p>
                            )}

                        </div>

                    </div>

                    <div className="
                        bg-slate-900 border border-slate-800
                        rounded-xl overflow-hidden
                    ">

                        <div className="
                            flex flex-wrap justify-between
                            gap-3 p-5
                        ">

                            <input
                                value={search}
                                onChange={event =>
                                    setSearch(event.target.value)
                                }
                                placeholder="Search class or method..."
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
                                <option value="exclusive">
                                    Highest average exclusive
                                </option>

                                <option value="average">
                                    Highest average inclusive
                                </option>

                                <option value="total">
                                    Highest total exclusive
                                </option>

                                <option value="invocations">
                                    Most invocations
                                </option>
                            </select>

                        </div>

                        <div className="overflow-x-auto">

                            <table className="
                                w-full text-sm text-left whitespace-nowrap
                            ">

                                <thead className="bg-slate-950 text-slate-400">

                                <tr>

                                    {[
                                        'Class',
                                        'Method',
                                        'Calls',
                                        'Avg. Inclusive',
                                        'Avg. Exclusive',
                                        'Maximum',
                                        'Total Exclusive',
                                        'Failures'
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

                                {sortedMethods.map(method => (

                                    <tr
                                        key={`${method.className}.${method.methodName}`}
                                        className="
                                                border-t border-slate-800
                                                hover:bg-slate-800/40
                                            "
                                    >

                                        <td
                                            className="px-5 py-4"
                                            title={method.className}
                                        >
                                            {method.className.split('.').pop()}
                                        </td>

                                        <td className="px-5 py-4 text-cyan-400">
                                            {method.methodName}()
                                        </td>

                                        <td className="px-5 py-4">
                                            {method.invocationCount}
                                        </td>

                                        <td className="px-5 py-4">
                                            {method.averageExecutionTime.toFixed(2)} ms
                                        </td>

                                        <td className="px-5 py-4 text-amber-400">
                                            {method.averageExclusiveTime.toFixed(2)} ms
                                        </td>

                                        <td className="px-5 py-4">
                                            {method.maxExecutionTime} ms
                                        </td>

                                        <td className="px-5 py-4">
                                            {(method.totalExclusiveTime / 1000).toFixed(2)} s
                                        </td>

                                        <td className="px-5 py-4 text-red-400">
                                            {method.failedInvocations}
                                        </td>

                                    </tr>

                                ))}

                                {sortedMethods.length === 0 && (
                                    <tr>
                                        <td
                                            colSpan={8}
                                            className="
                                                    py-10 text-center
                                                    text-slate-500
                                                "
                                        >
                                            No matching methods.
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