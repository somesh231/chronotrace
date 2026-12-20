import {
    useEffect,
    useMemo,
    useState
} from 'react';

import {
    GitCompare,
    TrendingUp,
    TrendingDown,
    AlertTriangle,
    RefreshCw
} from 'lucide-react';

import { getTraceTree } from '../services/api';

import {
    compareTraceTrees
} from '../utils/traceComparison';

import TraceTree from './TraceTree';

import type {
    TraceTreeNode
} from '../types/trace';

interface MethodComparisonProps {

    originalTraceId: string;

    replayTraceId: string;

}

export default function MethodComparison({

                                             originalTraceId,

                                             replayTraceId

                                         }: MethodComparisonProps) {

    const [originalTree, setOriginalTree] =
        useState<TraceTreeNode[]>([]);

    const [replayTree, setReplayTree] =
        useState<TraceTreeNode[]>([]);

    const [loading, setLoading] =
        useState(true);

    const [error, setError] =
        useState<string | null>(null);

    const [filter, setFilter] =
        useState('ALL');

    const [refreshKey, setRefreshKey] =
        useState(0);

    useEffect(() => {

        const controller =
            new AbortController();

        async function loadTrees() {

            setLoading(true);

            setError(null);

            try {

                const [original, replay] =
                    await Promise.all([

                        getTraceTree(
                            originalTraceId,
                            controller.signal
                        ),

                        getTraceTree(
                            replayTraceId,
                            controller.signal
                        )

                    ]);

                if (!controller.signal.aborted) {

                    setOriginalTree(original);

                    setReplayTree(replay);

                }

            } catch (err) {

                if (!controller.signal.aborted) {

                    setError(

                        err instanceof Error

                            ? err.message

                            : 'Unable to load execution trees'

                    );

                }

            } finally {

                if (!controller.signal.aborted) {

                    setLoading(false);

                }

            }

        }

        void loadTrees();

        return () => controller.abort();

    }, [
        originalTraceId,
        replayTraceId,
        refreshKey
    ]);

    const comparisons = useMemo(

        () => compareTraceTrees(
            originalTree,
            replayTree
        ),

        [originalTree, replayTree]

    );

    const filteredComparisons =
        comparisons.filter(method =>

            filter === 'ALL' ||
            method.result === filter

        );

    const improvedMethods =
        comparisons.filter(
            method => method.result === 'IMPROVED'
        );

    const regressedMethods =
        comparisons.filter(
            method => method.result === 'REGRESSED'
        );

    const topImprovement =
        improvedMethods[0];

    const topRegression =
        regressedMethods[0];

    if (loading) {

        return (

            <div className="
                bg-slate-900 border border-slate-800
                rounded-xl p-8 text-center
                text-slate-400
            ">

                Comparing method execution trees...

            </div>

        );

    }

    if (
        error ||
        originalTree.length === 0 ||
        replayTree.length === 0
    ) {

        return (

            <div className="
                bg-amber-500/10
                border border-amber-500/30
                rounded-xl p-5 space-y-3
            ">

                <p className="text-amber-400">

                    {error ??
                        'One or both execution trees are unavailable.'}

                </p>

                <button

                    onClick={() =>
                        setRefreshKey(previous => previous + 1)
                    }

                    className="
                        flex items-center gap-2
                        text-cyan-400 text-sm
                    "

                >

                    <RefreshCw size={16} />

                    Retry Comparison

                </button>

            </div>

        );

    }

    return (

        <div className="space-y-6">

            <div className="
                flex items-center gap-3
            ">

                <GitCompare
                    size={25}
                    className="text-cyan-400"
                />

                <div>

                    <h2 className="
                        text-xl font-semibold text-white
                    ">

                        Method-Level Comparison

                    </h2>

                    <p className="
                        text-sm text-slate-400 mt-1
                    ">

                        Compare estimated exclusive execution times.

                    </p>

                </div>

            </div>

            <div className="
                grid grid-cols-1 md:grid-cols-3 gap-4
            ">

                <div className="
                    bg-slate-900 border border-slate-800
                    rounded-xl p-5
                ">

                    <p className="text-sm text-slate-400">

                        Compared Methods

                    </p>

                    <p className="
                        text-3xl font-bold text-white mt-2
                    ">

                        {comparisons.length}

                    </p>

                </div>

                <div className="
                    bg-slate-900 border border-slate-800
                    rounded-xl p-5
                ">

                    <p className="
                        flex items-center gap-2
                        text-sm text-emerald-400
                    ">

                        <TrendingUp size={18} />

                        Improved Methods

                    </p>

                    <p className="
                        text-3xl font-bold
                        text-emerald-400 mt-2
                    ">

                        {improvedMethods.length}

                    </p>

                </div>

                <div className="
                    bg-slate-900 border border-slate-800
                    rounded-xl p-5
                ">

                    <p className="
                        flex items-center gap-2
                        text-sm text-red-400
                    ">

                        <TrendingDown size={18} />

                        Regressed Methods

                    </p>

                    <p className="
                        text-3xl font-bold text-red-400 mt-2
                    ">

                        {regressedMethods.length}

                    </p>

                </div>

            </div>

            {topImprovement && (

                <div className="
                    bg-emerald-500/10
                    border border-emerald-500/30
                    rounded-xl p-5
                ">

                    <h3 className="
                        font-semibold text-emerald-400
                    ">

                        Largest Observed Improvement

                    </h3>

                    <p className="text-white mt-3 break-all">

                        {topImprovement.className.split('.').pop()}

                        .{topImprovement.methodName}()

                    </p>

                    <p className="
                        text-3xl font-bold
                        text-emerald-400 mt-2
                    ">

                        {topImprovement.timeSaved} ms saved

                    </p>

                    <p className="text-sm text-slate-400 mt-2">

                        Exclusive time:
                        {' '}
                        {topImprovement.originalExclusiveTime} ms
                        {' → '}
                        {topImprovement.replayExclusiveTime} ms

                    </p>

                </div>

            )}

            {topRegression && (

                <div className="
                    bg-red-500/10
                    border border-red-500/30
                    rounded-xl p-5
                ">

                    <h3 className="
                        flex items-center gap-2
                        text-red-400 font-semibold
                    ">

                        <AlertTriangle size={20} />

                        Largest Observed Regression

                    </h3>

                    <p className="text-white mt-3 break-all">

                        {topRegression.className.split('.').pop()}

                        .{topRegression.methodName}()

                    </p>

                    <p className="
                        text-2xl font-bold text-red-400 mt-2
                    ">

                        {Math.abs(topRegression.timeSaved)} ms slower

                    </p>

                </div>

            )}

            <div className="
                bg-slate-900 border border-slate-800
                rounded-xl overflow-hidden
            ">

                <div className="
                    flex flex-wrap justify-between
                    items-center gap-3 p-5
                ">

                    <h3 className="
                        text-lg font-semibold text-white
                    ">

                        Method Performance Breakdown

                    </h3>

                    <select

                        value={filter}

                        onChange={event =>
                            setFilter(event.target.value)
                        }

                        className="
                            bg-slate-950 border border-slate-700
                            rounded-lg px-4 py-2
                        "

                    >

                        <option value="ALL">
                            All Methods
                        </option>

                        <option value="IMPROVED">
                            Improved
                        </option>

                        <option value="REGRESSED">
                            Regressed
                        </option>

                        <option value="UNCHANGED">
                            Unchanged
                        </option>

                        <option value="ADDED">
                            Added
                        </option>

                        <option value="REMOVED">
                            Removed
                        </option>

                    </select>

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
                                'Method',
                                'Original Calls',
                                'Replay Calls',
                                'Original Inclusive',
                                'Replay Inclusive',
                                'Original Exclusive',
                                'Replay Exclusive',
                                'Failures (O/R)',
                                'Time Saved',
                                'Change',
                                'Result'
                            ].map(header => (

                                <th
                                    key={header}
                                    className="px-4 py-4"
                                >

                                    {header}

                                </th>

                            ))}

                        </tr>

                        </thead>

                        <tbody>

                        {filteredComparisons.map(method => (

                            <tr

                                key={method.key}

                                className="
                                        border-t border-slate-800
                                        hover:bg-slate-800/40
                                    "

                            >

                                <td className="px-4 py-4">

                                    <p className="text-cyan-400">

                                        {method.methodName}()

                                    </p>

                                    <p className="
                                            text-xs text-slate-500
                                        ">

                                        {method.className.split('.').pop()}

                                    </p>

                                </td>

                                <td className="px-4 py-4">
                                    {method.originalCalls}
                                </td>

                                <td className="px-4 py-4">
                                    {method.replayCalls}
                                </td>

                                <td className="px-4 py-4">
                                    {method.originalInclusiveTime} ms
                                </td>

                                <td className="px-4 py-4">
                                    {method.replayInclusiveTime} ms
                                </td>

                                <td className="px-4 py-4">
                                    {method.originalExclusiveTime} ms
                                </td>

                                <td className="px-4 py-4">
                                    {method.replayExclusiveTime} ms
                                </td>

                                <td className="px-4 py-4">
                                    {method.originalFailures}
                                    {' / '}
                                    {method.replayFailures}
                                </td>

                                <td className={`
                                        px-4 py-4
                                        ${
                                    method.timeSaved > 0
                                        ? 'text-emerald-400'
                                        : method.timeSaved < 0
                                            ? 'text-red-400'
                                            : 'text-slate-400'
                                }
                                    `}>

                                    {method.timeSaved} ms

                                </td>

                                <td className="px-4 py-4">

                                    {method.improvementPercentage !== null

                                        ? `${method.improvementPercentage.toFixed(2)}%`

                                        : 'N/A'

                                    }

                                </td>

                                <td className={`
                                        px-4 py-4
                                        ${
                                    method.result === 'IMPROVED'
                                        ? 'text-emerald-400'
                                        : method.result === 'REGRESSED'
                                            ? 'text-red-400'
                                            : 'text-amber-400'
                                }
                                    `}>

                                    {method.result}

                                </td>

                            </tr>

                        ))}

                        {filteredComparisons.length === 0 && (

                            <tr>

                                <td
                                    colSpan={11}
                                    className="
                                            py-8 text-center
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

            <div className="
                grid grid-cols-1 xl:grid-cols-2 gap-5
            ">

                <div className="
                    bg-slate-900 border border-slate-800
                    rounded-xl p-5 overflow-x-auto
                ">

                    <h3 className="
                        text-lg font-semibold
                        text-amber-400 mb-5
                    ">

                        Original Execution Tree

                    </h3>

                    <TraceTree nodes={originalTree} />

                </div>

                <div className="
                    bg-slate-900 border border-slate-800
                    rounded-xl p-5 overflow-x-auto
                ">

                    <h3 className="
                        text-lg font-semibold
                        text-emerald-400 mb-5
                    ">

                        Replay Execution Tree

                    </h3>

                    <TraceTree nodes={replayTree} />

                </div>

            </div>

            <p className="text-xs text-slate-500">

                Results are based on captured spans.
                Missing spans, changed invocation counts
                and different runtime conditions may
                affect the comparison.

            </p>

        </div>

    );
}