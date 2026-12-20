import {

    useEffect,
    useState

} from 'react';

import {

    Play,
    RefreshCw,
    ShieldCheck,
    History,
    LoaderCircle

} from 'lucide-react';

import axios from 'axios';

import ReplayComparison from '../components/ReplayComparison';

import {

    getReplayableTraces,
    executeReplay,
    getReplayHistory

} from '../services/repalyApi.ts';

import type {

    ReplayHistory,
    ReplayableTrace

} from '../types/replay';

function getErrorMessage(error: unknown): string {

    if (axios.isAxiosError(error)) {

        const status = error.response?.status;

        if (status === 404) {

            return 'Original trace or replay endpoint not found.';

        }

        if (status === 429) {

            return 'Too many concurrent replays. Try again shortly.';

        }

        if (status === 400) {

            return 'This request is not eligible for replay.';

        }

        return error.message;

    }

    return error instanceof Error

        ? error.message

        : 'An unexpected error occurred';

}

export default function Replay() {

    const [traces, setTraces] =
        useState<ReplayableTrace[]>([]);

    const [history, setHistory] =
        useState<ReplayHistory[]>([]);

    const [selectedTraceId, setSelectedTraceId] =
        useState('');

    const [selectedReplay, setSelectedReplay] =
        useState<ReplayHistory | null>(null);

    const [loading, setLoading] =
        useState(true);

    const [replaying, setReplaying] =
        useState(false);

    const [error, setError] =
        useState<string | null>(null);

    const [search, setSearch] =
        useState('');

    const [refreshKey, setRefreshKey] =
        useState(0);

    useEffect(() => {

        const controller = new AbortController();

        async function loadData() {

            setLoading(true);
            setError(null);

            try {

                const [traceData, historyData] =
                    await Promise.all([

                        getReplayableTraces(
                            controller.signal
                        ),

                        getReplayHistory(
                            controller.signal
                        )

                    ]);

                if (!controller.signal.aborted) {

                    setTraces(traceData);
                    setHistory(historyData);

                }

            } catch (err) {

                if (!controller.signal.aborted) {

                    setError(getErrorMessage(err));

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

    const selectedTrace = traces.find(

        trace => trace.traceId === selectedTraceId

    );

    const filteredTraces = traces.filter(

        trace =>

            `${trace.requestMethod} ${trace.requestUri} ${trace.traceId}`

                .toLowerCase()

                .includes(search.toLowerCase())

    );

    async function handleReplay() {

        if (!selectedTraceId || replaying) {

            return;

        }

        setReplaying(true);
        setError(null);
        setSelectedReplay(null);

        try {

            const result =
                await executeReplay(selectedTraceId);

            setSelectedReplay(result);

            setHistory(previous => [

                result,

                ...previous.filter(
                    item => item.id !== result.id
                )

            ].slice(0, 100));

        } catch (err) {

            setError(getErrorMessage(err));

        } finally {

            setReplaying(false);

        }

    }

    return (

        <div className="space-y-6">

            <div className="
                flex flex-wrap items-center
                justify-between gap-4
            ">

                <div>

                    <h1 className="
                        text-3xl font-bold text-white
                    ">

                        Request Replay

                    </h1>

                    <p className="text-slate-400 mt-1">

                        Reproduce requests and compare performance.

                    </p>

                </div>

                <button

                    onClick={() =>
                        setRefreshKey(previous => previous + 1)
                    }

                    disabled={loading || replaying}

                    className="
                        flex items-center gap-2
                        bg-slate-800 hover:bg-slate-700
                        px-4 py-2 rounded-lg
                        disabled:opacity-50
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

            <div className="
                flex items-center gap-3
                bg-cyan-500/10
                border border-cyan-500/20
                rounded-xl p-4
            ">

                <ShieldCheck
                    size={24}
                    className="text-cyan-400 shrink-0"
                />

                <p className="text-sm text-slate-300">

                    Replay is restricted to explicitly
                    allowed local GET demo endpoints.

                </p>

            </div>

            {error && (

                <div className="
                    bg-red-500/10
                    border border-red-500/30
                    rounded-xl p-4 text-red-400
                ">

                    {error}

                </div>

            )}

            <div className="
                bg-slate-900 border border-slate-800
                rounded-xl p-6 space-y-5
            ">

                <h2 className="text-lg font-semibold text-white">

                    Select Original Request

                </h2>

                <input

                    type="text"

                    value={search}

                    onChange={event =>
                        setSearch(event.target.value)
                    }

                    placeholder="Search endpoint or trace ID..."

                    className="
                        w-full bg-slate-950
                        border border-slate-700
                        rounded-lg px-4 py-3
                    "

                />

                <select

                    value={selectedTraceId}

                    disabled={loading || replaying}

                    onChange={event =>
                        setSelectedTraceId(event.target.value)
                    }

                    className="
                        w-full bg-slate-950
                        border border-slate-700
                        rounded-lg px-4 py-3
                    "

                >

                    <option value="">

                        {loading

                            ? 'Loading requests...'

                            : 'Select a recorded request'

                        }

                    </option>

                    {filteredTraces.map(trace => (

                        <option

                            key={trace.traceId}

                            value={trace.traceId}

                        >

                            {trace.requestMethod}{' '}
                            {trace.requestUri}{' | '}
                            {trace.executionTime} ms{' | '}
                            HTTP {trace.responseStatus}{' | '}
                            {new Date(
                                trace.timestamp
                            ).toLocaleString()}{' | '}
                            {trace.traceId.slice(0, 8)}

                        </option>

                    ))}

                </select>

                {selectedTrace && (

                    <div className="
                        grid grid-cols-2 md:grid-cols-4
                        gap-4 bg-slate-950
                        rounded-lg p-4
                    ">

                        <div>

                            <p className="text-xs text-slate-500">
                                Method
                            </p>

                            <p className="text-cyan-400 mt-1">

                                {selectedTrace.requestMethod}

                            </p>

                        </div>

                        <div>

                            <p className="text-xs text-slate-500">
                                Endpoint
                            </p>

                            <p className="text-sm mt-1 break-all">

                                {selectedTrace.requestUri}

                            </p>

                        </div>

                        <div>

                            <p className="text-xs text-slate-500">
                                Original Latency
                            </p>

                            <p className="text-amber-400 mt-1">

                                {selectedTrace.executionTime} ms

                            </p>

                        </div>

                        <div>

                            <p className="text-xs text-slate-500">
                                HTTP Status
                            </p>

                            <p className={

                                   selectedTrace.failed

                                       ? 'text-red-400 mt-1'

                                       : 'text-emerald-400 mt-1'

                               }>

                                {selectedTrace.responseStatus}

                            </p>

                        </div>

                    </div>

                )}

                <button

                    onClick={handleReplay}

                    disabled={
                        !selectedTrace ||
                        replaying ||
                        loading
                    }

                    className="
                        flex items-center justify-center
                        gap-2 w-full
                        bg-cyan-600 hover:bg-cyan-700
                        rounded-lg px-5 py-3
                        font-medium text-white
                        disabled:opacity-50
                        disabled:cursor-not-allowed
                    "

                >

                    {replaying

                        ? <LoaderCircle
                            size={20}
                            className="animate-spin"
                        />

                        : <Play size={20} />

                    }

                    {replaying

                        ? 'Executing Replay...'

                        : 'Execute Replay'

                    }

                </button>

            </div>

            {selectedReplay && (

                <ReplayComparison replay={selectedReplay} />

            )}

            <div className="
                bg-slate-900 border border-slate-800
                rounded-xl overflow-hidden
            ">

                <div className="flex items-center gap-3 p-5">

                    <History
                        size={21}
                        className="text-cyan-400"
                    />

                    <h2 className="
                        text-lg font-semibold text-white
                    ">

                        Replay History

                    </h2>

                </div>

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
                                'Endpoint',
                                'Original',
                                'Replay',
                                'Improvement',
                                'Result',
                                'Replayed At',
                                'Action'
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

                        {history.map(item => (

                            <tr

                                key={item.id}

                                className="
                                        border-t border-slate-800
                                        hover:bg-slate-800/40
                                    "

                            >

                                <td className="px-5 py-4">

                                        <span className="text-cyan-400">

                                            {item.requestMethod}

                                        </span>

                                    {' '}{item.requestUri}

                                </td>

                                <td className="px-5 py-4">

                                    {item.originalExecutionTime} ms

                                </td>

                                <td className="px-5 py-4">

                                    {item.replayExecutionTime !== null

                                        ? `${item.replayExecutionTime} ms`

                                        : 'N/A'

                                    }

                                </td>

                                <td className={`
                                        px-5 py-4
                                        ${
                                    item.improvementPercentage === null

                                        ? 'text-slate-400'

                                        : item.improvementPercentage > 0

                                            ? 'text-emerald-400'

                                            : item.improvementPercentage < 0

                                                ? 'text-red-400'

                                                : 'text-slate-400'
                                }
                                    `}>

                                    {item.improvementPercentage !== null

                                        ? `${item.improvementPercentage.toFixed(2)}%`

                                        : 'N/A'

                                    }

                                </td>

                                <td className={`
                                        px-5 py-4
                                        ${
                                    item.result === 'IMPROVED'

                                        ? 'text-emerald-400'

                                        : item.result === 'REGRESSED'

                                            ? 'text-red-400'

                                            : 'text-amber-400'
                                }
                                    `}>

                                    {item.result.replace(/_/g, ' ')}

                                </td>

                                <td className="
                                        px-5 py-4 text-slate-400
                                    ">

                                    {new Date(
                                        item.replayedAt
                                    ).toLocaleString()}

                                </td>

                                <td className="px-5 py-4">

                                    <button

                                        onClick={() =>
                                            setSelectedReplay(item)
                                        }

                                        disabled={replaying}

                                        className="
                                                text-cyan-400
                                                hover:underline
                                                disabled:opacity-50
                                            "

                                    >

                                        View Details

                                    </button>

                                </td>

                            </tr>

                        ))}

                        {history.length === 0 && (

                            <tr>

                                <td

                                    colSpan={7}

                                    className="
                                            py-10 text-center
                                            text-slate-500
                                        "

                                >

                                    {loading

                                        ? 'Loading replay history...'

                                        : 'No replay history available.'

                                    }

                                </td>

                            </tr>

                        )}

                        </tbody>

                    </table>

                </div>

            </div>

        </div>

    );

}