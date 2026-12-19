import { useMemo } from 'react';

import type { TraceTreeNode } from '../types/trace';

interface WaterfallChartProps {
    nodes: TraceTreeNode[];
    requestStartTime: string;
    requestDuration: number;
}

interface FlatSpan {
    node: TraceTreeNode;
    depth: number;
}

function flattenTree(
    nodes: TraceTreeNode[],
    depth = 0
): FlatSpan[] {

    return nodes.flatMap(node => [

        { node, depth },

        ...flattenTree(
            node.children,
            depth + 1
        )

    ]);
}

const COLORS = [
    '#38bdf8',
    '#a78bfa',
    '#34d399',
    '#fbbf24',
    '#f472b6'
];

export default function WaterfallChart({
                                           nodes,
                                           requestStartTime,
                                           requestDuration
                                       }: WaterfallChartProps) {

    const spans = useMemo(
        () => flattenTree(nodes),
        [nodes]
    );

    const origin = new Date(
        requestStartTime
    ).getTime();

    const totalDuration = Math.max(
        requestDuration,
        1,
        ...spans.map(({ node }) =>
            Math.max(
                new Date(node.startTime).getTime() - origin,
                0
            ) + node.executionTime
        )
    );

    const ticks = [0, 25, 50, 75, 100];

    return (

        <div className="
            bg-slate-900 border border-slate-800
            rounded-xl p-5
        ">

            <h2 className="text-lg font-semibold text-white">
                Execution Waterfall
            </h2>

            <p className="text-sm text-slate-500 mt-1 mb-6">
                Method execution timeline relative to request start
            </p>

            {spans.length === 0 ? (

                <p className="py-8 text-center text-slate-500">
                    No execution timeline available.
                </p>

            ) : (

                <div className="overflow-x-auto">

                    <div className="min-w-[650px]">

                        <div className="flex mb-4">

                            <div className="
                                w-64 shrink-0 text-xs
                                text-slate-500
                            ">
                                Method
                            </div>

                            <div className="
                                relative flex-1 h-6
                            ">

                                {ticks.map(tick => (

                                    <span
                                        key={tick}
                                        style={{
                                            left: `${tick}%`,
                                            transform:
                                                tick === 100
                                                    ? 'translateX(-100%)'
                                                    : 'translateX(-50%)'
                                        }}
                                        className="
                                            absolute text-xs
                                            text-slate-500
                                        "
                                    >
                                        {Math.round(
                                            totalDuration * tick / 100
                                        )} ms
                                    </span>

                                ))}

                            </div>

                        </div>

                        <div className="space-y-3">

                            {spans.map(({ node, depth }) => {

                                const startOffset = Math.max(
                                    new Date(node.startTime).getTime()
                                    - origin,
                                    0
                                );

                                const left = Math.min(
                                    startOffset / totalDuration * 100,
                                    100
                                );

                                const width = Math.min(
                                    node.executionTime /
                                    totalDuration * 100,
                                    100 - left
                                );

                                const color = node.failed
                                    ? '#ef4444'
                                    : COLORS[depth % COLORS.length];

                                return (

                                    <div
                                        key={node.spanId}
                                        className="flex items-center"
                                    >

                                        <div
                                            className="
                                                w-64 shrink-0
                                                pr-3 text-xs
                                                text-slate-300 truncate
                                            "
                                            style={{
                                                paddingLeft:
                                                    Math.min(depth, 8) * 12
                                            }}
                                            title={
                                                `${node.className}.${node.methodName}`
                                            }
                                        >
                                            {node.className.split('.').pop()}
                                            .{node.methodName}()
                                        </div>

                                        <div className="
                                            relative flex-1
                                            h-8 rounded-md
                                            bg-slate-950
                                        ">

                                            {ticks.map(tick => (

                                                <div
                                                    key={tick}
                                                    className="
                                                        absolute top-0
                                                        bottom-0 border-l
                                                        border-slate-800
                                                    "
                                                    style={{
                                                        left: `${tick}%`
                                                    }}
                                                />

                                            ))}

                                            <div
                                                className="
                                                    absolute top-1 bottom-1
                                                    rounded-sm
                                                    flex items-center
                                                    justify-center
                                                    overflow-hidden
                                                "
                                                style={{
                                                    left: `${left}%`,
                                                    width: `${width}%`,
                                                    minWidth:
                                                        node.executionTime === 0
                                                            ? '2px'
                                                            : undefined,
                                                    backgroundColor: color
                                                }}
                                                title={
                                                    `${node.methodName}: ` +
                                                    `${node.executionTime} ms`
                                                }
                                            >

                                                {width > 12 && (
                                                    <span className="
                                                        text-xs font-semibold
                                                        text-slate-950
                                                        whitespace-nowrap
                                                    ">
                                                        {node.executionTime} ms
                                                    </span>
                                                )}

                                            </div>

                                        </div>

                                        <div className="
                                            w-20 shrink-0
                                            text-right text-xs
                                            text-slate-400
                                        ">
                                            {node.executionTime} ms
                                        </div>

                                    </div>

                                );

                            })}

                        </div>

                    </div>

                </div>

            )}

        </div>

    );
}