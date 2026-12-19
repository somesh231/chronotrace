import { useState } from 'react';

import {
    ChevronDown,
    ChevronRight,
    CheckCircle,
    XCircle,
    Code2
} from 'lucide-react';

import type { TraceTreeNode } from '../types/trace';

interface TraceTreeProps {
    nodes: TraceTreeNode[];
}

interface TraceNodeProps {
    node: TraceTreeNode;
}

function TraceNode({ node }: TraceNodeProps) {

    const [expanded, setExpanded] = useState(true);

    const hasChildren = node.children.length > 0;

    const childDuration = node.children.reduce(
        (total, child) => total + child.executionTime,
        0
    );

    const exclusiveTime = Math.max(
        node.executionTime - childDuration,
        0
    );

    const shortClassName =
        node.className.split('.').pop();

    return (

        <div>

            <div className="
                flex flex-wrap items-center gap-3
                p-3 rounded-lg
                hover:bg-slate-800/50
            ">

                {hasChildren ? (

                    <button
                        onClick={() => setExpanded(v => !v)}
                        aria-label={
                            expanded ? 'Collapse method' : 'Expand method'
                        }
                        aria-expanded={expanded}
                        className="text-slate-400"
                    >
                        {expanded
                            ? <ChevronDown size={17} />
                            : <ChevronRight size={17} />}
                    </button>

                ) : (

                    <div className="w-[17px]" />

                )}

                <Code2
                    size={17}
                    className="text-cyan-400"
                />

                <div className="flex-1 min-w-40">

                    <p className="
                        text-sm font-medium text-slate-200
                        break-all
                    ">
                        {shortClassName}.{node.methodName}()
                    </p>

                    <p className="text-xs text-slate-500 mt-1">
                        Depth: {node.depth}
                    </p>

                </div>

                <div className="text-right">

                    <p className="
                        text-sm font-medium text-amber-400
                    ">
                        {node.executionTime} ms
                    </p>

                    <p className="text-xs text-slate-500">
                        Exclusive: {exclusiveTime} ms
                    </p>

                </div>

                {node.failed ? (

                    <XCircle
                        size={18}
                        className="text-red-400"
                    />

                ) : (

                    <CheckCircle
                        size={18}
                        className="text-emerald-400"
                    />

                )}

            </div>

            {node.errorMessage && (
                <p className="
                    ml-10 mb-2 text-xs text-red-400
                ">
                    {node.errorMessage}
                </p>
            )}

            {expanded && hasChildren && (

                <div className="
                    ml-5 pl-3 border-l border-slate-700
                ">

                    {node.children.map(child => (

                        <TraceNode
                            key={child.spanId}
                            node={child}
                        />

                    ))}

                </div>

            )}

        </div>

    );
}

export default function TraceTree({
                                      nodes
                                  }: TraceTreeProps) {

    return (

        <div className="
            bg-slate-900 border border-slate-800
            rounded-xl p-5
        ">

            <h2 className="text-lg font-semibold text-white">
                Method Execution Tree
            </h2>

            <p className="text-sm text-slate-500 mt-1 mb-5">
                Parent-child method execution hierarchy
            </p>

            {nodes.length === 0 ? (

                <p className="py-8 text-center text-slate-500">
                    No method spans available for this request.
                </p>

            ) : (

                nodes.map(node => (

                    <TraceNode
                        key={node.spanId}
                        node={node}
                    />

                ))

            )}

        </div>

    );
}