interface StatusBadgeProps {
    status: number;
}

export default function StatusBadge({
                                        status
                                    }: StatusBadgeProps) {

    let color: string;

    if (status >= 500) {
        color = 'bg-red-500/10 text-red-400';
    } else if (status >= 400) {
        color = 'bg-orange-500/10 text-orange-400';
    } else if (status >= 300) {
        color = 'bg-blue-500/10 text-blue-400';
    } else if (status >= 200) {
        color = 'bg-emerald-500/10 text-emerald-400';
    } else {
        color = 'bg-slate-800 text-slate-400';
    }

    return (
        <span className={`
            inline-flex items-center
            rounded-md px-2.5 py-1
            text-xs font-semibold
            ${color}
        `}>
            {status}
        </span>
    );
}