import type { LucideIcon } from 'lucide-react';

interface MetricCardProps {
    title: string;
    value: string | number;
    description: string;
    icon: LucideIcon;
    color?: string;
}

export default function MetricCard({
                                       title,
                                       value,
                                       description,
                                       icon: Icon,
                                       color = 'text-cyan-400'
                                   }: MetricCardProps) {

    return (

        <div className="
            bg-slate-900
            border border-slate-800
            rounded-xl p-5
            hover:border-slate-600
            transition-colors
        ">

            <div className="
                flex items-center justify-between
                mb-4
            ">

                <p className="
                    text-sm font-medium
                    text-slate-400
                ">
                    {title}
                </p>

                <div className="
                    bg-slate-800
                    rounded-lg p-2
                ">

                    <Icon
                        size={20}
                        className={color}
                    />

                </div>

            </div>

            <h2 className="
                text-3xl font-bold text-white
                tabular-nums
            ">
                {value}
            </h2>

            <p className="
                text-xs text-slate-500
                mt-2
            ">
                {description}
            </p>

        </div>

    );
}