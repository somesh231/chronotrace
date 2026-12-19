import {
    useEffect,
    useMemo,
    useState
} from 'react';

import {
    Search,
    RefreshCw,
    ChevronLeft,
    ChevronRight,
    ArrowUpRight
} from 'lucide-react';

import { Link } from 'react-router-dom';

import { getAllTraces } from '../services/api';
import StatusBadge from '../components/StatusBadge';

import type { RequestTrace } from '../types/trace';

const PAGE_SIZE = 10;

export default function RequestTraces() {

    const [traces, setTraces] =
        useState<RequestTrace[]>([]);

    const [search, setSearch] = useState('');

    const [filter, setFilter] = useState('all');

    const [sort, setSort] = useState('latest');

    const [page, setPage] = useState(1);

    const [loading, setLoading] = useState(true);

    const [error, setError] =
        useState<string | null>(null);

    const [refreshKey, setRefreshKey] = useState(0);

    useEffect(() => {

        const controller = new AbortController();

        const loadTraces = async () => {

            try {
                setLoading(true);
                setError(null);

                const data = await getAllTraces(
                    controller.signal
                );

                if (!controller.signal.aborted) {
                    setTraces(data);
                }

            } catch (err) {

                if (!controller.signal.aborted) {
                    setError('Unable to load request traces.');
                    console.error(err);
                }

            } finally {

                if (!controller.signal.aborted) {
                    setLoading(false);
                }

            }
        };

        void loadTraces();

        return () => controller.abort();

    }, [refreshKey]);

    const filteredTraces = useMemo(() => {

        const query = search.trim().toLowerCase();

        const result = traces.filter(trace => {

            const matchesSearch =
                trace.requestUri.toLowerCase()
                    .includes(query) ||
                trace.traceId.toLowerCase()
                    .includes(query) ||
                trace.requestMethod.toLowerCase()
                    .includes(query);

            let matchesFilter = true;

            if (filter === 'failed') {
                matchesFilter = trace.failed;
            }

            if (filter === 'slow') {
                matchesFilter = trace.slowRequest;
            }

            if (filter === 'success') {
                matchesFilter =
                    trace.responseStatus >= 200 &&
                    trace.responseStatus < 300;
            }

            return matchesSearch && matchesFilter;
        });

        return result.sort((a, b) => {

            if (sort === 'slowest') {
                return b.executionTime - a.executionTime;
            }

            if (sort === 'fastest') {
                return a.executionTime - b.executionTime;
            }

            return new Date(b.timestamp).getTime() -
                new Date(a.timestamp).getTime();
        });

    }, [traces, search, filter, sort]);

    const totalPages = Math.max(
        1,
        Math.ceil(filteredTraces.length / PAGE_SIZE)
    );

    const currentPage = Math.min(page, totalPages);

    const startIndex = (currentPage - 1) * PAGE_SIZE;

    const visibleTraces = filteredTraces.slice(
        startIndex,
        startIndex + PAGE_SIZE
    );

    return (

        <div className="space-y-6">

            <div className="
                flex flex-wrap justify-between
                items-center gap-4
            ">

                <div>
                    <h1 className="text-3xl font-bold text-white">
                        Request Traces
                    </h1>

                    <p className="text-slate-400 mt-1">
                        Investigate individual HTTP requests.
                    </p>
                </div>

                <button
                    onClick={() => setRefreshKey(v => v + 1)}
                    disabled={loading}
                    className="
                        flex items-center gap-2
                        bg-cyan-600 hover:bg-cyan-500
                        disabled:opacity-50
                        rounded-lg px-4 py-2 text-white
                    "
                >
                    <RefreshCw
                        size={17}
                        className={loading ? 'animate-spin' : ''}
                    />
                    Refresh
                </button>

            </div>

            <div className="
                bg-slate-900 border border-slate-800
                rounded-xl p-4 flex flex-wrap gap-3
            ">

                <div className="relative flex-1 min-w-48">

                    <Search
                        size={18}
                        className="
                            absolute left-3 top-3
                            text-slate-500
                        "
                    />

                    <input
                        value={search}
                        onChange={event => {
                            setSearch(event.target.value);
                            setPage(1);
                        }}
                        placeholder="Search URI, method or trace ID..."
                        className="
                            w-full bg-slate-950
                            border border-slate-700
                            rounded-lg pl-10 pr-4 py-2.5
                            text-sm outline-none
                            focus:border-cyan-500
                        "
                    />

                </div>

                <select
                    value={filter}
                    onChange={event => {
                        setFilter(event.target.value);
                        setPage(1);
                    }}
                    className="
                        bg-slate-950 border border-slate-700
                        rounded-lg px-4 py-2 text-sm
                    "
                >
                    <option value="all">All requests</option>
                    <option value="success">Successful</option>
                    <option value="failed">Failed</option>
                    <option value="slow">Slow requests</option>
                </select>

                <select
                    value={sort}
                    onChange={event => {
                        setSort(event.target.value);
                        setPage(1);
                    }}
                    className="
                        bg-slate-950 border border-slate-700
                        rounded-lg px-4 py-2 text-sm
                    "
                >
                    <option value="latest">Latest first</option>
                    <option value="slowest">Slowest first</option>
                    <option value="fastest">Fastest first</option>
                </select>

            </div>

            {loading ? (

                <div className="py-20 text-center text-slate-400">
                    Loading request traces...
                </div>

            ) : error ? (

                <div className="
                    p-5 rounded-xl bg-red-500/10
                    border border-red-500/30 text-red-400
                ">
                    {error}
                </div>

            ) : (

                <div className="
                    bg-slate-900 border border-slate-800
                    rounded-xl overflow-hidden
                ">

                    <div className="overflow-x-auto">

                        <table className="
                            w-full text-sm text-left
                            whitespace-nowrap
                        ">

                            <thead className="
                                bg-slate-950 text-slate-400
                            ">

                            <tr>
                                {[
                                    'Trace ID',
                                    'Method',
                                    'Endpoint',
                                    'Status',
                                    'Duration',
                                    'Timestamp',
                                    'Details'
                                ].map(header => (
                                    <th
                                        key={header}
                                        className="px-5 py-4 font-medium"
                                    >
                                        {header}
                                    </th>
                                ))}
                            </tr>

                            </thead>

                            <tbody>

                            {visibleTraces.map(trace => (

                                <tr
                                    key={trace.id}
                                    className="
                                            border-t border-slate-800
                                            hover:bg-slate-800/40
                                        "
                                >

                                    <td className="
                                            px-5 py-4 font-mono
                                            text-xs text-slate-400
                                        ">
                                        {trace.traceId.slice(0, 8)}...
                                    </td>

                                    <td className="
                                            px-5 py-4 font-medium
                                            text-cyan-400
                                        ">
                                        {trace.requestMethod}
                                    </td>

                                    <td className="px-5 py-4">
                                        {trace.requestUri}
                                    </td>

                                    <td className="px-5 py-4">
                                        <StatusBadge
                                            status={trace.responseStatus}
                                        />
                                    </td>

                                    <td className={`
                                            px-5 py-4 font-medium
                                            ${trace.slowRequest
                                        ? 'text-amber-400'
                                        : 'text-slate-300'}
                                        `}>
                                        {trace.executionTime} ms
                                    </td>

                                    <td className="
                                            px-5 py-4 text-slate-400
                                        ">
                                        {new Date(trace.timestamp)
                                            .toLocaleString()}
                                    </td>

                                    <td className="px-5 py-4">

                                        <Link
                                            to={`/traces/${trace.traceId}`}
                                            className="
                                                    flex items-center gap-1
                                                    text-cyan-400
                                                    hover:text-cyan-300
                                                "
                                        >
                                            View
                                            <ArrowUpRight size={15} />
                                        </Link>

                                    </td>

                                </tr>

                            ))}

                            {visibleTraces.length === 0 && (
                                <tr>
                                    <td
                                        colSpan={7}
                                        className="
                                                py-12 text-center
                                                text-slate-500
                                            "
                                    >
                                        No matching request traces found.
                                    </td>
                                </tr>
                            )}

                            </tbody>

                        </table>

                    </div>

                    <div className="
                        flex flex-wrap items-center
                        justify-between gap-4
                        p-4 border-t border-slate-800
                    ">

                        <p className="text-sm text-slate-400">

                            Showing {
                            filteredTraces.length
                                ? startIndex + 1
                                : 0
                        }–{
                            Math.min(
                                startIndex + PAGE_SIZE,
                                filteredTraces.length
                            )
                        } of {filteredTraces.length} requests

                        </p>

                        <div className="flex items-center gap-3">

                            <button
                                disabled={currentPage === 1}
                                onClick={() =>
                                    setPage(currentPage - 1)
                                }
                                aria-label="Previous page"
                                className="
                                    p-2 rounded-lg bg-slate-800
                                    disabled:opacity-30
                                "
                            >
                                <ChevronLeft size={18} />
                            </button>

                            <span className="text-sm">
                                {currentPage} / {totalPages}
                            </span>

                            <button
                                disabled={currentPage >= totalPages}
                                onClick={() =>
                                    setPage(currentPage + 1)
                                }
                                aria-label="Next page"
                                className="
                                    p-2 rounded-lg bg-slate-800
                                    disabled:opacity-30
                                "
                            >
                                <ChevronRight size={18} />
                            </button>

                        </div>

                    </div>

                </div>

            )}

        </div>
    );
}