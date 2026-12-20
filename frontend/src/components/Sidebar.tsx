import {
    Activity,
    LayoutDashboard,
    ListTree,
    Network,
    Gauge,
    Layers,
    History,
    Sparkles,
    FlaskConical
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
        name: 'Benchmark Lab',
        path: '/benchmarks',
        icon: FlaskConical
    },

    {
        name: 'AI Analysis',
        path: '/ai-analysis',
        icon: Sparkles
    }

];

export default function Sidebar() {

    return (

        <aside className="flex w-full flex-col border-r border-slate-800 bg-slate-950 md:w-64 md:shrink-0">

            <div className="border-b border-slate-800 p-6">

                <div className="flex items-center gap-3">

                    <div className="rounded-xl bg-cyan-500/10 p-3">

                        <Activity
                            size={26}
                            className="text-cyan-400"
                        />

                    </div>

                    <div>

                        <h1 className="text-xl font-bold text-white">
                            ChronoTrace
                        </h1>

                        <p className="text-xs text-slate-500">
                            Performance Intelligence
                        </p>

                    </div>

                </div>

            </div>

            <nav className="flex-1 space-y-2 p-4">

                {navigation.map(item => {

                    const Icon = item.icon;

                    return (

                        <NavLink
                            key={item.path}
                            to={item.path}
                            end={item.path === '/'}
                            className={({ isActive }) =>

                                `flex items-center gap-3 rounded-lg px-4 py-3 text-sm font-medium transition-colors ${

                                    isActive

                                        ? 'bg-cyan-500/10 text-cyan-400'

                                        : 'text-slate-400 hover:bg-slate-800 hover:text-white'

                                }`

                            }
                        >

                            <Icon size={19} />

                            {item.name}

                        </NavLink>

                    );
                })}

            </nav>

            <div className="border-t border-slate-800 p-5">

                <p className="text-xs text-slate-500">
                    ChronoTrace v0.1.0
                </p>

                <p className="mt-1 text-xs text-emerald-400">
                    Development Environment
                </p>

            </div>

        </aside>

    );
}