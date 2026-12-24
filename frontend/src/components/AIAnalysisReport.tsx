import {
    Sparkles,
    Database,
    AlertTriangle,
    Clock,
    CheckCircle2,
    Lightbulb,
    Search,
    ShieldAlert,
    Activity
} from "lucide-react";

import {
    BarChart,
    Bar,
    XAxis,
    YAxis,
    CartesianGrid,
    Tooltip,
    ResponsiveContainer
} from "recharts";

import type { AIAnalysisResult } from "../types/ai";

interface AIAnalysisReportProps {
    result: AIAnalysisResult;
}

function formatMs(value: number | null): string {
    return value === null
        ? "N/A"
        : `${value.toFixed(2)} ms`;
}

function priorityColor(priority: string): string {

    switch (priority.toUpperCase()) {

        case "HIGH":
            return "bg-red-500/10 text-red-400";

        case "MEDIUM":
            return "bg-amber-500/10 text-amber-400";

        default:
            return "bg-blue-500/10 text-blue-400";
    }
}

interface ReportSectionProps {
    title: string;
    items: string[];
    color?: string;
}

function ReportSection({
                           title,
                           items,
                           color = "text-slate-300"
                       }: ReportSectionProps) {

    return (
        <div className="rounded-xl border border-slate-800
                        bg-slate-900 p-5">

            <h3 className="mb-4 font-semibold text-white">
                {title}
            </h3>

            {items.length === 0 ? (

                <p className="text-sm text-slate-500">
                    No entries available.
                </p>

            ) : (

                <ul className="space-y-3">

                    {items.map((item, index) => (

                        <li
                            key={index}
                            className={`flex gap-3 text-sm ${color}`}
                        >
                            <span className="text-slate-500">
                                •
                            </span>

                            <span>{item}</span>
                        </li>

                    ))}

                </ul>

            )}
        </div>
    );
}

export default function AIAnalysisReport({
                                             result
                                         }: AIAnalysisReportProps) {

    const report = result.rootCauseReport;

    const analysis = result.analysis;

    const candidate = report.primaryCandidate;

    const isCached = result.source === "CACHE";

    const isFallback = result.source === "RULE_BASED";

    const SourceIcon = isCached
        ? Database
        : isFallback
            ? AlertTriangle
            : Sparkles;

    const sourceLabel = isCached
        ? "Retrieved from persistent cache"
        : isFallback
            ? "Rule-based fallback"
            : "Gemini-generated analysis";

    const sourceColor = isCached
        ? "text-emerald-400"
        : isFallback
            ? "text-amber-400"
            : "text-violet-400";

    const latencyData = [
        {
            name: "Baseline",
            latency: report.baselineAverageLatency
        },
        {
            name: "Current",
            latency: report.currentAverageLatency
        }
    ];

    const metrics = [
        {
            title: "Baseline Latency",
            value: formatMs(report.baselineAverageLatency)
        },
        {
            title: "Current Latency",
            value: formatMs(report.currentAverageLatency)
        },
        {
            title: "Additional Latency",
            value: formatMs(report.additionalRequestLatency)
        },
        {
            title: "Regression",
            value: report.regressionPercentage === null
                ? "N/A"
                : `${report.regressionPercentage.toFixed(2)}%`
        }
    ];

    return (
        <div className="space-y-5">

            {/* Report source and metadata */}

            <div className="rounded-xl border border-slate-800
                            bg-slate-900 p-5">

                <div className="flex flex-wrap items-center
                                justify-between gap-3">

                    <div className={`flex items-center gap-2
                                     font-semibold ${sourceColor}`}>

                        <SourceIcon size={22} />

                        {sourceLabel}

                    </div>

                    <span className="rounded-lg bg-slate-800
                                     px-3 py-1 text-xs text-slate-300">
                        {result.status}
                    </span>

                </div>

                <div className="mt-5 grid grid-cols-2 gap-4
                                lg:grid-cols-4">

                    <div>
                        <p className="text-xs text-slate-500">
                            Model
                        </p>
                        <p className="mt-1 break-all text-sm
                                      text-slate-200">
                            {result.model}
                        </p>
                    </div>

                    <div>
                        <p className="text-xs text-slate-500">
                            Recorded Tokens
                        </p>
                        <p className="mt-1 text-sm text-slate-200">
                            {result.totalTokens ?? "N/A"}
                        </p>
                    </div>

                    <div>
                        <p className="text-xs text-slate-500">
                            AI Response Time
                        </p>
                        <p className="mt-1 text-sm text-slate-200">
                            {formatMs(result.aiResponseTime)}
                        </p>
                    </div>

                    <div>
                        <p className="text-xs text-slate-500">
                            Prompt Version
                        </p>
                        <p className="mt-1 text-sm text-slate-200">
                            {result.promptVersion}
                        </p>
                    </div>

                </div>

                <div className="mt-4 flex items-center gap-2
                                text-xs text-slate-500">

                    <Clock size={14} />

                    Generated: {
                    new Date(result.generatedAt).toLocaleString()
                }

                </div>

                {isCached && (
                    <p className="mt-3 text-sm text-emerald-400">
                        This request consumed no additional Gemini tokens.
                    </p>
                )}

                {isFallback && (
                    <p className="mt-3 text-sm text-amber-400">
                        Fallback reason: {
                        result.fallbackReason ?? "Unknown"
                    }
                    </p>
                )}

            </div>

            {/* Deterministic performance metrics */}

            <div className="grid grid-cols-2 gap-4 xl:grid-cols-4">

                {metrics.map(metric => (

                    <div
                        key={metric.title}
                        className="rounded-xl border border-slate-800
                                   bg-slate-900 p-4"
                    >
                        <p className="text-sm text-slate-400">
                            {metric.title}
                        </p>

                        <p className="mt-2 text-2xl font-bold
                                      text-white">
                            {metric.value}
                        </p>
                    </div>

                ))}

            </div>

            {/* Latency comparison chart */}

            <div className="rounded-xl border border-slate-800
                            bg-slate-900 p-5">

                <h3 className="mb-4 flex items-center gap-2
                               font-semibold text-white">

                    <Activity size={18} className="text-cyan-400" />

                    Benchmark Latency Comparison

                </h3>

                <div className="h-64">

                    <ResponsiveContainer width="100%" height="100%">

                        <BarChart data={latencyData}>

                            <CartesianGrid
                                stroke="#334155"
                                strokeDasharray="3 3"
                            />

                            <XAxis
                                dataKey="name"
                                stroke="#94a3b8"
                            />

                            <YAxis
                                stroke="#94a3b8"
                                unit=" ms"
                            />

                            <Tooltip
                                contentStyle={{
                                    background: "#1e293b",
                                    border: "1px solid #334155"
                                }}
                                itemStyle={{ color: "#ffffff" }}
                            />

                            <Bar
                                dataKey="latency"
                                name="Average latency (ms)"
                                fill="#8b5cf6"
                                radius={[6, 6, 0, 0]}
                                maxBarSize={100}
                            />

                        </BarChart>

                    </ResponsiveContainer>

                </div>
            </div>

            {/* Primary regression candidate */}

            <div className="rounded-xl border border-slate-800
                            bg-slate-900 p-5">

                <h3 className="flex items-center gap-2
                               font-semibold text-white">

                    <Search size={20} className="text-amber-400" />

                    Primary Regression Candidate

                </h3>

                <p className="mt-3 text-sm text-slate-400">
                    Deterministic analysis: {report.analysisStatus}
                </p>

                <p className="mt-1 text-sm text-slate-400">
                    Regression status: {report.regressionStatus}
                </p>

                <p className="mt-1 text-sm text-slate-400">
                    Evidence quality: {report.evidenceQuality}
                </p>

                {candidate ? (

                    <>

                        <p className="mt-4 break-all font-mono
                                      text-sm text-amber-400">

                            {candidate.className}.
                            {candidate.methodName}()

                        </p>

                        <div className="mt-4 grid grid-cols-1
                                        gap-3 sm:grid-cols-3">

                            <div className="rounded-lg bg-slate-800 p-3">
                                <p className="text-xs text-slate-400">
                                    Baseline Exclusive Time
                                </p>
                                <p className="mt-2 font-semibold">
                                    {formatMs(
                                        candidate.baselineAverageExclusiveTime
                                    )}
                                </p>
                            </div>

                            <div className="rounded-lg bg-slate-800 p-3">
                                <p className="text-xs text-slate-400">
                                    Current Exclusive Time
                                </p>
                                <p className="mt-2 font-semibold">
                                    {formatMs(
                                        candidate.currentAverageExclusiveTime
                                    )}
                                </p>
                            </div>

                            <div className="rounded-lg bg-slate-800 p-3">
                                <p className="text-xs text-slate-400">
                                    Additional Execution Time
                                </p>
                                <p className="mt-2 font-semibold
                                              text-amber-400">
                                    {formatMs(
                                        candidate.additionalExecutionTime
                                    )}
                                </p>
                            </div>

                        </div>

                        <p className="mt-4 text-sm text-slate-300">
                            Regression contribution: {
                            candidate.regressionContributionPercentage
                            === null
                                ? "N/A"
                                : `${candidate
                                    .regressionContributionPercentage
                                    .toFixed(2)}%`
                        }
                        </p>

                        <p className="mt-2 text-sm text-slate-400">
                            {candidate.observation}
                        </p>

                    </>

                ) : (

                    <p className="mt-4 text-sm text-slate-500">
                        No primary candidate was identified.
                    </p>

                )}

                <p className="mt-4 text-xs text-slate-500">
                    A regression candidate is not proof of an
                    underlying source-code defect.
                </p>

            </div>

            {/* AI summary */}

            <div className="rounded-xl border border-slate-800
                            bg-slate-900 p-5">

                <div className="flex flex-wrap items-center
                                justify-between gap-3">

                    <h3 className="flex items-center gap-2
                                   font-semibold text-white">

                        <Sparkles
                            size={20}
                            className="text-violet-400"
                        />

                        Analysis Summary

                    </h3>

                    <span className="rounded-lg bg-slate-800
                                     px-3 py-1 text-xs text-slate-300">

                        Confidence: {analysis.confidence}

                    </span>

                </div>

                <p className="mt-4 whitespace-pre-wrap
                              leading-relaxed text-slate-300">

                    {analysis.summary}

                </p>

                {analysis.primarySuspect && (

                    <p className="mt-4 break-all text-sm
                                  text-violet-400">

                        Reported suspect: {analysis.primarySuspect}

                    </p>

                )}

            </div>

            <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">

                <ReportSection
                    title="Observed Facts"
                    items={analysis.observedFacts}
                />

                <ReportSection
                    title="Potential Causes — Hypotheses"
                    items={analysis.potentialCauses}
                />

            </div>

            {/* AI recommendations */}

            <div className="rounded-xl border border-slate-800
                            bg-slate-900 p-5">

                <h3 className="mb-5 flex items-center gap-2
                               font-semibold text-white">

                    <Lightbulb
                        size={20}
                        className="text-amber-400"
                    />

                    Optimization Recommendations

                </h3>

                {analysis.recommendations.length === 0 && (

                    <p className="text-sm text-slate-500">
                        No recommendations available.
                    </p>

                )}

                <div className="space-y-4">

                    {analysis.recommendations.map(
                        (recommendation, index) => (

                            <div
                                key={index}
                                className="rounded-xl border border-slate-700
                                       bg-slate-800/50 p-4"
                            >

                                <div className="flex flex-wrap items-center
                                            justify-between gap-2">

                                    <h4 className="font-semibold text-white">
                                        {index + 1}. {recommendation.title}
                                    </h4>

                                    <span className={`rounded-md px-2 py-1
                                    text-xs ${priorityColor(
                                        recommendation.priority
                                    )}`}>

                                    {recommendation.priority}

                                </span>

                                </div>

                                <p className="mt-3 text-sm text-slate-300">
                                    {recommendation.description}
                                </p>

                                <div className="mt-4 space-y-3 text-sm">

                                    <div>
                                        <p className="font-medium
                                                  text-cyan-400">
                                            Supporting Evidence
                                        </p>

                                        <p className="mt-1 text-slate-400">
                                            {recommendation.supportingEvidence}
                                        </p>
                                    </div>

                                    <div>
                                        <p className="font-medium
                                                  text-blue-400">
                                            Verification Step
                                        </p>

                                        <p className="mt-1 text-slate-400">
                                            {recommendation.verificationStep}
                                        </p>
                                    </div>

                                    <div>
                                        <p className="font-medium
                                                  text-emerald-400">
                                            Expected Benefit
                                        </p>

                                        <p className="mt-1 text-slate-400">
                                            {recommendation.expectedBenefit}
                                        </p>
                                    </div>

                                </div>
                            </div>

                        ))}

                </div>

            </div>

            {/* Method regression details */}

            <div className="rounded-xl border border-slate-800
                            bg-slate-900 p-5">

                <h3 className="mb-4 font-semibold text-white">
                    Method-Level Regression Details
                </h3>

                <div className="overflow-x-auto">

                    <table className="w-full text-left text-sm">

                        <thead className="border-b border-slate-700
                                          text-slate-400">

                        <tr>
                            <th className="p-3">Method</th>
                            <th className="p-3">Baseline</th>
                            <th className="p-3">Current</th>
                            <th className="p-3">Additional Time</th>
                            <th className="p-3">Status</th>
                        </tr>

                        </thead>

                        <tbody>

                        {report.methodRegressions.map(method => (

                            <tr
                                key={`${method.className}.${method.methodName}`}
                                className="border-b border-slate-800"
                            >

                                <td className="p-3">

                                    <p className="font-medium
                                                      text-slate-200">

                                        {method.className
                                            .split(".").pop()}.
                                        {method.methodName}()

                                    </p>

                                </td>

                                <td className="p-3 text-slate-300">
                                    {formatMs(
                                        method.baselineAverageExclusiveTime
                                    )}
                                </td>

                                <td className="p-3 text-slate-300">
                                    {formatMs(
                                        method.currentAverageExclusiveTime
                                    )}
                                </td>

                                <td className={`p-3 ${
                                    method.additionalExecutionTime > 0
                                        ? "text-red-400"
                                        : "text-emerald-400"
                                }`}>

                                    {formatMs(
                                        method.additionalExecutionTime
                                    )}

                                </td>

                                <td className="p-3 text-slate-300">
                                    {method.status}
                                </td>

                            </tr>

                        ))}

                        </tbody>
                    </table>

                </div>

            </div>

            {/* Evidence coverage */}

            <div className="rounded-xl border border-slate-800
                            bg-slate-900 p-5">

                <h3 className="mb-4 flex items-center gap-2
                               font-semibold text-white">

                    <ShieldAlert size={18} />

                    Evidence Coverage

                </h3>

                {[
                    {
                        name: "Baseline Benchmark",
                        evidence: report.baselineEvidence
                    },
                    {
                        name: "Current Benchmark",
                        evidence: report.currentEvidence
                    }
                ].map(item => (

                    <div key={item.name} className="mb-4">

                        <div className="flex justify-between
                                        text-sm text-slate-300">

                            <span>{item.name}</span>

                            <span>
                                {item.evidence
                                    .evidenceCoveragePercentage
                                    .toFixed(2)}%
                            </span>

                        </div>

                        <div className="mt-2 h-2 overflow-hidden
                                        rounded-full bg-slate-800">

                            <div
                                className="h-full rounded-full
                                           bg-cyan-500"
                                style={{
                                    width: `${Math.min(
                                        100,
                                        Math.max(
                                            0,
                                            item.evidence
                                                .evidenceCoveragePercentage
                                        )
                                    )}%`
                                }}
                            />

                        </div>

                        <p className="mt-2 text-xs text-slate-500">
                            {item.evidence.analysedSamples} analysed /
                            {" "}
                            {item.evidence.totalSamples} total samples
                        </p>

                    </div>

                ))}

            </div>

            <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">

                <ReportSection
                    title="Analysis Limitations"
                    items={analysis.limitations}
                    color="text-amber-200"
                />

                <ReportSection
                    title="Verification Steps"
                    items={analysis.verificationSteps}
                />

            </div>

            <div className="flex items-start gap-3 rounded-xl
                            border border-slate-800 bg-slate-900 p-4
                            text-sm text-slate-400">

                <CheckCircle2
                    size={20}
                    className="shrink-0 text-cyan-400"
                />

                Review AI-generated hypotheses against source code,
                profiling results and repeatable benchmarks before
                implementing optimization changes.

            </div>

        </div>
    );
}