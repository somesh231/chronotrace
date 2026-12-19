import { Outlet } from 'react-router-dom';
import { Activity } from 'lucide-react';

import Sidebar from '../components/Sidebar';

export default function DashboardLayout() {

    return (

        <div className="
            min-h-screen
            flex flex-col md:flex-row
            bg-[#0b1120]
        ">

            <Sidebar />

            <div className="flex-1 min-w-0">

                <header className="
                    h-16
                    flex items-center justify-between
                    px-6
                    border-b border-slate-800
                    bg-slate-950
                ">

                    <div className="
                        flex items-center gap-2
                        text-slate-300
                    ">

                        <Activity
                            size={18}
                            className="text-cyan-400"
                        />

                        <span className="text-sm">
                            Application Monitoring
                        </span>

                    </div>

                    <div className="
                        text-xs text-slate-400
                    ">
                        Local Environment
                    </div>

                </header>

                <main className="p-4 md:p-6 lg:p-8">

                    <Outlet />

                </main>

            </div>

        </div>

    );
}