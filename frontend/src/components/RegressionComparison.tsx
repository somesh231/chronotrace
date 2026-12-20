import {
    BarChart,
    Bar,
    XAxis,
    YAxis,
    CartesianGrid,
    Tooltip,
    Legend,
    ResponsiveContainer
} from 'recharts';

import {
    CheckCircle,
    XCircle,
    AlertTriangle
} from 'lucide-react';

import type {
    RegressionReport
} from '../types/benchmark';

interface RegressionComparisonProps {
    report: RegressionReport;
}

function formatValue(value: number | null): string {

    return value == null
        ? 'N/A'
        : `${value.toFixed(2)} ms`;
}

function formatPercentage(value: number | null): string {

    if (value == null) {
        return 'N/A';
    }

    return `${value > 0 ? '+' : ''}${value.toFixed(2)}%`;
}

export default function RegressionComparison({
                                                 report
                                             }: RegressionComparisonProps) {

    const passed = report.status === 'PASSED';

    const failed = report.status === 'FAILED';

    const StatusIcon = passed
        ? CheckCircle
        : failed
            ? XCircle
            : AlertTriangle;

    const statusColor = passed
        ? 'text-emerald-400'
        : failed
            ? 'text-red-400'
            : 'text-amber-400';

    const chartData = report.metrics

        .filter(metric =>
            metric.metric !== 'STANDARD_DEVIATION'
            && metric.baselineValue != null
            && metric.currentValue != null
        )

        .map(metric => ({
            metric: metric.metric,
            baseline: metric.baselineValue,
            current: metric.currentValue
        }));

    return (
        <div className="space-y-6">

            <div className="rounded-xl border border-slate-800 bg-slate-900 p-5">

                <div className="flex items-center gap-4">

                    <StatusIcon
                        className={statusColor}
                        size={36}
                    />

                    <div>

                        <h2 className={`text-xl font-bold ${statusColor}`}>
                            {report.status}
                        </h2>

                        <p className="text-slate-300">
                            {report.summary}
                        </p>

                    </div>

                </div>

                <div className="mt-5 grid gap-4 md:grid-cols-3">

                    <div>
                        <p className="text-sm text-slate-400">
                            Baseline
                        </p>
                        <p className="font-medium">
                            {report.baselineName}
                        </p>
                    </div>

                    <div>
                        <p className="text-sm text-slate-400">
                            Endpoint
                        </p>
                        <p className="font-medium">
                            {report.endpoint}
                        </p>
                    </div>

                    <div>
                        <p className="text-sm text-slate-400">
                            Allowed Regression
                        </p>
                        <p className="font-medium">
                            {report.regressionThreshold}%
                        </p>
                    </div>

                </div>

                {report.violations.length > 0 && (

                    <div className="mt-5 rounded-lg border border-amber-900 bg-amber-950/30 p-4">

                        <h3 className="font-semibold text-amber-400">
                            Comparison Findings
                        </h3>

                        <ul className="mt-2 list-disc space-y-1 pl-5 text-sm text-amber-200">

                            {report.violations.map((violation, index) => (

                                <li key={index}>
                                    {violation}
                                </li>

                            ))}

                        </ul>

                    </div>

                )}

            </div>

            {chartData.length > 0 && (

                <div className="rounded-xl border border-slate-800 bg-slate-900 p-5">

                    <h3 className="mb-5 text-lg font-semibold">
                        Baseline vs Current Performance
                    </h3>

                    <div className="h-80 w-full">

                        <ResponsiveContainer width="100%" height="100%">

                            <BarChart data={chartData}>

                                <CartesianGrid
                                    strokeDasharray="3 3"
                                    stroke="#334155"
                                />

                                <XAxis
                                    dataKey="metric"
                                    stroke="#94a3b8"
                                />

                                <YAxis
                                    stroke="#94a3b8"
                                    unit=" ms"
                                />

                                <Tooltip
                                    contentStyle={{
                                        backgroundColor: '#0f172a',
                                        border: '1px solid #334155'
                                    }}
                                />

                                <Legend />

                                <Bar
                                    dataKey="baseline"
                                    name="Baseline"
                                    fill="#22d3ee"
                                    radius={[4, 4, 0, 0]}
                                />

                                <Bar
                                    dataKey="current"
                                    name="Current"
                                    fill="#a78bfa"
                                    radius={[4, 4, 0, 0]}
                                />

                            </BarChart>

                        </ResponsiveContainer>

                    </div>

                </div>

            )}

            <div className="rounded-xl border border-slate-800 bg-slate-900 p-5">

                <h3 className="mb-4 text-lg font-semibold">
                    Detailed Metric Comparison
                </h3>

                <div className="overflow-x-auto">

                    <table className="w-full text-left text-sm">

                        <thead className="border-b border-slate-700 text-slate-400">

                        <tr>
                            <th className="p-3">Metric</th>
                            <th className="p-3">Baseline</th>
                            <th className="p-3">Current</th>
                            <th className="p-3">Difference</th>
                            <th className="p-3">Change</th>
                            <th className="p-3">Allowed Max</th>
                            <th className="p-3">Status</th>
                        </tr>

                        </thead>

                        <tbody>

                        {report.metrics.map(metric => (

                            <tr
                                key={metric.metric}
                                className="border-b border-slate-800"
                            >

                                <td className="p-3 font-medium">
                                    {metric.metric.replaceAll('_', ' ')}
                                </td>

                                <td className="p-3">
                                    {formatValue(metric.baselineValue)}
                                </td>

                                <td className="p-3">
                                    {formatValue(metric.currentValue)}
                                </td>

                                <td className="p-3">
                                    {formatValue(metric.absoluteChange)}
                                </td>

                                <td className="p-3">
                                    {formatPercentage(metric.percentageChange)}
                                </td>

                                <td className="p-3">
                                    {formatValue(metric.allowedMaximum)}
                                </td>

                                <td className={`p-3 font-medium ${
                                    metric.status === 'REGRESSED'
                                        ? 'text-red-400'
                                        : metric.status === 'IMPROVED'
                                            ? 'text-emerald-400'
                                            : metric.status === 'UNAVAILABLE'
                                                ? 'text-amber-400'
                                                : 'text-slate-300'
                                }`}>

                                    {metric.status.replaceAll('_', ' ')}

                                </td>

                            </tr>

                        ))}

                        </tbody>

                    </table>

                </div>

                <p className="mt-4 text-xs text-slate-500">
                    Average and P95 are enforced regression metrics.
                    Other metrics are informational.
                    Results are threshold-based and do not establish
                    statistical significance.
                </p>

            </div>

        </div>
    );
}