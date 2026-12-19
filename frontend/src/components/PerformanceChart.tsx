import {
    LineChart,
    Line,
    XAxis,
    YAxis,
    CartesianGrid,
    Tooltip,
    Legend,
    ResponsiveContainer
} from 'recharts';

import type {
    PerformanceTrend
} from '../types/analytics';

interface PerformanceChartProps {
    data: PerformanceTrend[];
}

export default function PerformanceChart({
                                             data
                                         }: PerformanceChartProps) {

    const chartData = data.map((item) => ({

        time: new Date(
            item.timeBucket
        ).getTime(),

        average: Number(
            item.averageResponseTime.toFixed(2)
        ),

        p95: Number(
            item.p95.toFixed(2)
        ),

        requests: item.totalRequests

    }));

    return (

        <div className="
            bg-slate-900
            border border-slate-800
            rounded-xl p-5
        ">

            <h2 className="
                text-lg font-semibold text-white
            ">
                Response Time Trend
            </h2>

            <p className="
                text-sm text-slate-500
                mt-1 mb-6
            ">
                Average and P95 response latency
            </p>

            {chartData.length === 0 ? (

                <div className="
                    h-80 flex items-center
                    justify-center text-slate-500
                ">
                    No performance data available
                </div>

            ) : (

                <div className="h-80 w-full">

                    <ResponsiveContainer
                        width="100%"
                        height="100%"
                    >

                        <LineChart data={chartData}>

                            <CartesianGrid
                                strokeDasharray="3 3"
                                stroke="#1e293b"
                            />

                            <XAxis
                                dataKey="time"
                                type="number"
                                scale="time"
                                domain={['dataMin', 'dataMax']}
                                tickFormatter={(value) =>
                                    new Date(value)
                                        .toLocaleTimeString([], {
                                            hour: '2-digit',
                                            minute: '2-digit'
                                        })
                                }
                                stroke="#64748b"
                                tick={{ fontSize: 12 }}
                            />

                            <YAxis
                                stroke="#64748b"
                                tick={{ fontSize: 12 }}
                                tickFormatter={(value) =>
                                    `${value} ms`
                                }
                                width={75}
                            />

                            <Tooltip
                                labelFormatter={(value) =>
                                    new Date(Number(value))
                                        .toLocaleString()
                                }
                                contentStyle={{
                                    backgroundColor: '#0f172a',
                                    border: '1px solid #334155',
                                    borderRadius: '10px'
                                }}
                            />

                            <Legend />

                            <Line
                                type="linear"
                                dataKey="average"
                                name="Average latency"
                                stroke="#34d399"
                                strokeWidth={2}
                                dot={chartData.length === 1}
                            />

                            <Line
                                type="linear"
                                dataKey="p95"
                                name="P95 latency"
                                stroke="#38bdf8"
                                strokeWidth={2}
                                dot={chartData.length === 1}
                            />

                        </LineChart>

                    </ResponsiveContainer>

                </div>

            )}

        </div>

    );
}