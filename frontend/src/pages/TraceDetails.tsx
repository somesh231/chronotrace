import {
    useEffect,
    useState
} from 'react';

import {
    useParams,
    Link
} from 'react-router-dom';

import {
    ArrowLeft,
    Clock,
    Layers,
    GitBranch,
    AlertTriangle,
    RefreshCw
} from 'lucide-react';

import MetricCard from '../components/MetricCard';
import StatusBadge from '../components/StatusBadge';
import TraceTree from '../components/TraceTree';
import WaterfallChart from '../components/WaterfallChart';

import {
    getTraceById,
    getTraceTree
} from '../services/api';

import type {
    RequestTrace,
    TraceTreeNode
} from '../types/trace';

function flattenNodes(
    nodes: TraceTreeNode[]
): TraceTreeNode[] {

    return nodes.flatMap(node => [

        node,

        ...flattenNodes(node.children)

    ]);
}

function calculateExclusiveTime(
    node: TraceTreeNode
): number {

    const childTime = node.children.reduce(
        (total, child) =>
            total + child.executionTime,
        0
    );

    return Math.max(
        node.executionTime - childTime,
        0
    );
}

export default function TraceDetails() {

    const { traceId } = useParams<{
        traceId: string;
    }>();

    const [trace, setTrace] =
        useState<RequestTrace | null>(null);

    const [tree, setTree] =
        useState<TraceTreeNode[]>([]);

    const [loading, setLoading] = useState(true);

    const [error, setError] =
        useState<string | null>(null);

    const [refreshKey, setRefreshKey] = useState(0);

    useEffect(() => {

        if (!traceId) {
            setError('Missing trace ID.');
            setLoading(false);
            return;
        }

        const controller = new AbortController();

        const loadTraceDetails = async () => {

            try {

                setLoading(true);
                setError(null);

                const [traceData, treeData] =
                    await Promise.all([

                        getTraceById(
                            traceId,
                            controller.signal
                        ),

                        getTraceTree(
                            traceId,
                            controller.signal
                        )

                    ]);

                if (!controller.signal.aborted) {

                    setTrace(traceData);
                    setTree(treeData);

                }

            } catch (err) {

                if (!controller.signal.aborted) {

                    setError(
                        err instanceof Error
                            ? err.message
                            : 'Unable to load trace details.'
                    );

                }

            } finally {

                if (!controller.signal.aborted) {
                    setLoading(false);
                }

            }

        };

        void loadTraceDetails();

        return () => controller.abort();

    }, [traceId, refreshKey]);

    const allSpans = flattenNodes(tree);

    const maximumDepth = Math.max(
        0,
        ...allSpans.map(node => node.depth)
    );

    const bottleneck = allSpans.reduce<
        TraceTreeNode | null
    >((current, node) => {

        if (!current) {
            return node;
        }

        return calculateExclusiveTime(node) >
        calculateExclusiveTime(current)
            ? node
            : current;

    }, null);

    const bottleneckTime = bottleneck
        ? calculateExclusiveTime(bottleneck)
        : 0;

    const bottleneckPercentage =
        trace && trace.executionTime > 0
            ? bottleneckTime / trace.executionTime * 100
            : 0;

    return (

        <div className="space-y-6">

            <div className="
                flex items-center justify-between
            ">

                <Link
                    to="/traces"
                    className="
                        flex items-center gap-2
                        text-sm text-cyan-400
                        hover:text-cyan-300
                    "
                >
                    <ArrowLeft size={18} />
                    Back to Request Traces
                </Link>

                <button
                    disabled={loading}
                    onClick={() => setRefreshKey(v => v + 1)}
                    className="
                        flex items-center gap-2
                        rounded-lg px-4 py-2
                        bg-slate-800 text-slate-200
                        disabled:opacity-50
                    "
                >
                    <RefreshCw
                        size={16}
                        className={loading ? 'animate-spin' : ''}
                    />
                    Refresh
                </button>

            </div>

            {loading ? (

                <div className="py-20 text-center text-slate-400">
                    Loading trace details...
                </div>

            ) : error ? (

                <div className="
                    bg-red-500/10 border border-red-500/30
                    rounded-xl p-5 text-red-400
                ">
                    {error}
                </div>

            ) : trace ? (

                <>

                    <div className="
                        bg-slate-900 border border-slate-800
                        rounded-xl p-6
                    ">

                        <div className="
                            flex flex-wrap items-center gap-3
                        ">

                            <span className="
                                text-cyan-400 font-semibold
                            ">
                                {trace.requestMethod}
                            </span>

                            <h1 className="
                                text-2xl font-bold
                                text-white break-all
                            ">
                                {trace.requestUri}
                            </h1>

                            <StatusBadge
                                status={trace.responseStatus}
                            />

                        </div>

                        <p className="
                            mt-4 text-sm text-slate-400
                            font-mono break-all
                        ">
                            Trace ID: {trace.traceId}
                        </p>

                        <p className="
                            mt-2 text-sm text-slate-500
                        ">
                            {new Date(trace.timestamp)
                                .toLocaleString()}
                        </p>

                        {trace.errorMessage && (

                            <p className="
                                mt-4 text-sm text-red-400
                            ">
                                Error: {trace.errorMessage}
                            </p>

                        )}

                    </div>

                    <div className="
                        grid grid-cols-1 md:grid-cols-3 gap-5
                    ">

                        <MetricCard
                            title="Request Duration"
                            value={`${trace.executionTime} ms`}
                            description="Total HTTP execution time"
                            icon={Clock}
                        />

                        <MetricCard
                            title="Captured Spans"
                            value={allSpans.length}
                            description="Recorded method executions"
                            icon={Layers}
                            color="text-purple-400"
                        />

                        <MetricCard
                            title="Maximum Depth"
                            value={maximumDepth}
                            description="Deepest captured method level"
                            icon={GitBranch}
                            color="text-emerald-400"
                        />

                    </div>

                    {bottleneck && (

                        <div className="
                            bg-amber-500/5
                            border border-amber-500/20
                            rounded-xl p-5
                        ">

                            <div className="
                                flex items-center gap-2
                                text-amber-400
                            ">

                                <AlertTriangle size={20} />

                                <h2 className="font-semibold">
                                    Largest Exclusive Duration
                                </h2>

                            </div>

                            <p className="
                                text-slate-200 mt-3
                                font-medium break-all
                            ">
                                {bottleneck.className.split('.').pop()}
                                .{bottleneck.methodName}()
                            </p>

                            <p className="
                                text-sm text-slate-400 mt-2
                            ">
                                Estimated exclusive execution time:
                                {' '}{bottleneckTime} ms
                            </p>

                            <p className="
                                text-sm text-slate-400 mt-1
                            ">
                                Approximately {
                                bottleneckPercentage.toFixed(2)
                            }% of total request duration.
                            </p>

                        </div>

                    )}

                    <WaterfallChart
                        nodes={tree}
                        requestStartTime={trace.timestamp}
                        requestDuration={trace.executionTime}
                    />

                    <TraceTree nodes={tree} />

                </>

            ) : null}

        </div>

    );
}