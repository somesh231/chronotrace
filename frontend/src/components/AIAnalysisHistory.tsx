import {
    History,
    Eye,
    Trash2,
    Database
} from "lucide-react";

import type {
    AIAnalysisHistoryResponse
} from "../types/ai";

interface AIAnalysisHistoryProps {
    history: AIAnalysisHistoryResponse[];
    selectedAnalysisId?: string;
    busy: boolean;
    onView: (analysisId: string) => void;
    onInvalidate: (analysisId: string) => void;
}

export default function AIAnalysisHistory({
                                              history,
                                              selectedAnalysisId,
                                              busy,
                                              onView,
                                              onInvalidate
                                          }: AIAnalysisHistoryProps) {

    return (
        <div className="rounded-xl border border-slate-800
                        bg-slate-900 p-5">

            <h3 className="mb-5 flex items-center gap-2
                           font-semibold text-white">

                <History size={20} className="text-violet-400" />

                AI Analysis History

            </h3>

            {history.length === 0 ? (

                <div className="flex flex-col items-center
                                justify-center py-12 text-slate-500">

                    <Database size={36} />

                    <p className="mt-3">
                        No AI reports have been generated yet.
                    </p>

                </div>

            ) : (

                <div className="overflow-x-auto">

                    <table className="w-full text-left text-sm">

                        <thead className="border-b border-slate-700
                                          text-slate-400">

                        <tr>
                            <th className="p-3">Endpoint</th>
                            <th className="p-3">Source</th>
                            <th className="p-3">Tokens</th>
                            <th className="p-3">Cache Hits</th>
                            <th className="p-3">Cache Status</th>
                            <th className="p-3">Generated</th>
                            <th className="p-3">Actions</th>
                        </tr>

                        </thead>

                        <tbody>

                        {history.map(item => (

                            <tr
                                key={item.analysisId}
                                className={`border-b border-slate-800
                                        ${
                                    selectedAnalysisId
                                    === item.analysisId
                                        ? "bg-violet-500/10"
                                        : "hover:bg-slate-800/50"
                                }`}
                            >

                                <td className="p-3">

                                    <p className="font-medium
                                                      text-slate-200">

                                        {item.endpoint}

                                    </p>

                                    <p className="mt-1 text-xs
                                                      text-slate-500">

                                        {item.analysisId.slice(0, 8)}

                                    </p>

                                </td>

                                <td className="p-3">

                                        <span className={`rounded-md
                                            px-2 py-1 text-xs ${
                                            item.source === "LLM"
                                                ? "bg-violet-500/10 text-violet-400"
                                                : "bg-amber-500/10 text-amber-400"
                                        }`}>

                                            {item.source}

                                        </span>

                                </td>

                                <td className="p-3 text-slate-300">
                                    {item.totalTokens ?? "N/A"}
                                </td>

                                <td className="p-3 text-slate-300">
                                    {item.cacheHits}
                                </td>

                                <td className="p-3">

                                        <span className={
                                                  item.cacheValid
                                                      ? "text-emerald-400"
                                                      : "text-slate-500"
                                              }>

                                            {item.cacheValid
                                                ? "Active"
                                                : "Inactive"}

                                        </span>

                                </td>

                                <td className="p-3 text-xs
                                                   text-slate-400">

                                    {new Date(
                                        item.createdAt
                                    ).toLocaleString()}

                                </td>

                                <td className="p-3">

                                    <div className="flex gap-2">

                                        <button
                                            type="button"
                                            disabled={busy}
                                            title="View report"
                                            aria-label="View report"
                                            onClick={() =>
                                                onView(item.analysisId)
                                            }
                                            className="rounded-lg
                                                    bg-slate-800 p-2
                                                    text-cyan-400
                                                    hover:bg-slate-700
                                                    disabled:opacity-40"
                                        >

                                            <Eye size={17} />

                                        </button>

                                        <button
                                            type="button"
                                            disabled={
                                                busy || !item.cacheValid
                                            }
                                            title="Invalidate cache"
                                            aria-label="Invalidate cache"
                                            onClick={() =>
                                                onInvalidate(
                                                    item.analysisId
                                                )
                                            }
                                            className="rounded-lg
                                                    bg-slate-800 p-2
                                                    text-red-400
                                                    hover:bg-slate-700
                                                    disabled:opacity-40"
                                        >

                                            <Trash2 size={17} />

                                        </button>

                                    </div>

                                </td>

                            </tr>

                        ))}

                        </tbody>

                    </table>

                </div>

            )}

            <p className="mt-4 text-xs text-slate-500">
                Invalidating a cache does not delete the stored report.
            </p>

        </div>
    );
}