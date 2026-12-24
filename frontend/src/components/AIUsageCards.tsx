import {
    BrainCircuit,
    Database,
    Coins,
    Zap,
    Clock,
    ShieldCheck
} from "lucide-react";

import {
    PieChart,
    Pie,
    Cell,
    Tooltip,
    ResponsiveContainer
} from "recharts";

import type { AIUsageStats } from "../types/ai";

interface AIUsageCardsProps {
    stats: AIUsageStats | null;
}

export default function AIUsageCards({
                                         stats
                                     }: AIUsageCardsProps) {

    if (!stats) {
        return (
            <div className="rounded-xl border border-slate-800
                            bg-slate-900 p-6 text-slate-400">
                AI usage statistics are unavailable.
            </div>
        );
    }

    const cards = [
        {
            title: "Generated Reports",
            value: stats.totalAnalyses.toLocaleString(),
            icon: BrainCircuit,
            color: "text-violet-400"
        },
        {
            title: "Cache Hits",
            value: stats.cacheHits.toLocaleString(),
            icon: Database,
            color: "text-emerald-400"
        },
        {
            title: "Recorded Tokens",
            value: stats.totalTokens.toLocaleString(),
            icon: Coins,
            color: "text-cyan-400"
        },
        {
            title: "Estimated Tokens Saved",
            value: stats.estimatedTokensSaved.toLocaleString(),
            icon: Zap,
            color: "text-amber-400"
        },
        {
            title: "Cache Hit Rate",
            value: `${stats.cacheHitRate.toFixed(2)}%`,
            icon: ShieldCheck,
            color: "text-emerald-400"
        },
        {
            title: "Average AI Response",
            value: stats.averageAIResponseTime === null
                ? "N/A"
                : `${(
                    stats.averageAIResponseTime / 1000
                ).toFixed(2)}s`,
            icon: Clock,
            color: "text-blue-400"
        }
    ];

    const tokenData = [
        {
            name: "Input Tokens",
            value: stats.totalInputTokens,
            color: "#06b6d4"
        },
        {
            name: "Output Tokens",
            value: stats.totalOutputTokens,
            color: "#8b5cf6"
        }
    ];

    const requestData = [
        {
            name: "LLM Reports",
            value: stats.llmAnalyses,
            color: "#8b5cf6"
        },
        {
            name: "Cache Hits",
            value: stats.cacheHits,
            color: "#10b981"
        },
        {
            name: "Fallback Reports",
            value: stats.fallbackAnalyses,
            color: "#f59e0b"
        }
    ];

    const charts = [
        {
            title: "Token Distribution",
            data: tokenData
        },
        {
            title: "AI Request Distribution",
            data: requestData
        }
    ];

    return (
        <div className="space-y-5">

            <div className="grid grid-cols-1 gap-4
                            sm:grid-cols-2 xl:grid-cols-3">

                {cards.map((card) => {

                    const Icon = card.icon;

                    return (
                        <div
                            key={card.title}
                            className="rounded-xl border
                                       border-slate-800
                                       bg-slate-900 p-5"
                        >
                            <div className="flex items-center
                                            justify-between">

                                <p className="text-sm text-slate-400">
                                    {card.title}
                                </p>

                                <Icon
                                    size={20}
                                    className={card.color}
                                />
                            </div>

                            <p className={`mt-3 text-3xl
                                          font-bold ${card.color}`}>
                                {card.value}
                            </p>
                        </div>
                    );
                })}
            </div>

            <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">

                {charts.map((chart) => (

                    <div
                        key={chart.title}
                        className="rounded-xl border border-slate-800
                                   bg-slate-900 p-5"
                    >
                        <h3 className="font-semibold text-white">
                            {chart.title}
                        </h3>

                        {chart.data.some(item => item.value > 0) ? (

                            <div className="h-56">

                                <ResponsiveContainer
                                    width="100%"
                                    height="100%"
                                >
                                    <PieChart>
                                        <Pie
                                            data={chart.data}
                                            dataKey="value"
                                            nameKey="name"
                                            innerRadius={55}
                                            outerRadius={85}
                                            paddingAngle={3}
                                        >
                                            {chart.data.map(item => (
                                                <Cell
                                                    key={item.name}
                                                    fill={item.color}
                                                />
                                            ))}
                                        </Pie>

                                        <Tooltip
                                            contentStyle={{
                                                background: "#1e293b",
                                                border: "1px solid #334155",
                                                borderRadius: 8
                                            }}
                                            itemStyle={{
                                                color: "#ffffff"
                                            }}
                                        />
                                    </PieChart>
                                </ResponsiveContainer>

                            </div>

                        ) : (

                            <div className="flex h-56 items-center
                                            justify-center text-slate-500">
                                No usage data yet.
                            </div>

                        )}

                        <div className="flex flex-wrap
                                        justify-center gap-4">

                            {chart.data.map(item => (

                                <div
                                    key={item.name}
                                    className="flex items-center gap-2
                                               text-xs text-slate-400"
                                >
                                    <span
                                        className="h-3 w-3 rounded-full"
                                        style={{
                                            backgroundColor: item.color
                                        }}
                                    />

                                    {item.name}: {item.value}
                                </div>

                            ))}
                        </div>
                    </div>

                ))}
            </div>

            <p className="text-xs text-slate-500">
                Token savings are estimates. Provider calls without
                usage metadata may not be included in recorded totals.
            </p>

        </div>
    );
}