import {
    Activity,
    LayoutDashboard,
    ListTree,
    Network,
    Gauge,
    Layers,
    History,
    Sparkles
} from 'lucide-react';

import { NavLink } from 'react-router-dom';

const navigation = [
    {
        name: 'Overview',
        path: '/',
        icon: LayoutDashboard
    },
    {
        name: 'Request Traces',
        path: '/traces',
        icon: ListTree
    },
    {
        name: 'Endpoints',
        path: '/endpoints',
        icon: Network
    },
    {
        name: 'Bottlenecks',
        path: '/bottlenecks',
        icon: Gauge
    },
    {
        name: 'Queue Monitor',
        path: '/queue',
        icon: Layers
    },
    {
        name: 'Request Replay',
        path: '/replay',
        icon: History
    },
    {
        name: 'AI Analysis',
        path: '/ai-analysis',
        icon: Sparkles
    }
];

export default function Sidebar() {

    return (

        <aside className="
            w-full md:w-64
            bg-slate-950
            border-b md:border-b-0
            md:border-r border-slate-800
            flex flex-col shrink-0
        ">

            <div className="
                flex items-center gap-3
                px-6 py-7
                border-b border-slate-800
            ">

                <div className="
                    bg-cyan-500/10
                    rounded-xl p-2
                ">
                    <Activity
                        size={28}
                        className="text-cyan-400"
                    />
                </div>

                <div>
                    <h1 className="
                        text-xl font-bold text-white
                    ">
                        ChronoTrace
                    </h1>

                    <p className="
                        text-xs text-slate-500
                    ">
                        Performance Monitoring
                    </p>
                </div>

            </div>

            <nav className="
                flex-1 p-4
                space-y-2
            ">

                <p className="
                    text-xs font-semibold
                    text-slate-500
                    uppercase tracking-wider
                    px-3 mb-4
                ">
                    Monitoring
                </p>

                {navigation.map((item) => {

                    const Icon = item.icon;

                    return (

                        <NavLink
                            key={item.path}
                            to={item.path}
                            end={item.path === '/'}
                            className={({ isActive }) =>
                                `flex items-center gap-3
                                 px-4 py-3 rounded-lg
                                 text-sm transition-colors
                                 ${
                                    isActive
                                        ? 'bg-cyan-500/10 text-cyan-400'
                                        : 'text-slate-400 hover:bg-slate-800 hover:text-white'
                                }`
                            }
                        >

                            <Icon size={19} />

                            <span>{item.name}</span>

                        </NavLink>

                    );
                })}

            </nav>

            <div className="
                p-5 border-t border-slate-800
            ">

                <p className="text-sm text-slate-300">
                    ChronoTrace v0.1.0
                </p>

                <p className="text-xs text-slate-500 mt-1">
                    Development Environment
                </p>

            </div>

        </aside>

    );
}