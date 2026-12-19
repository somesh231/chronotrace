import {
    BrowserRouter,
    Routes,
    Route,
    Navigate
} from 'react-router-dom';

import DashboardLayout from './layouts/DashboardLayout';

import Dashboard from './pages/Dashboard';
import RequestTraces from './pages/RequestTraces';
import TraceDetails from './pages/TraceDetails';

function ComingSoon({
                        title
                    }: {
    title: string;
}) {

    return (

        <div className="
            bg-slate-900 border border-slate-800
            rounded-xl p-8
        ">

            <h1 className="text-2xl font-bold text-white">
                {title}
            </h1>

            <p className="text-slate-400 mt-3">
                This module will be implemented
                in an upcoming development stage.
            </p>

        </div>

    );
}

export default function App() {

    return (

        <BrowserRouter>

            <Routes>

                <Route element={<DashboardLayout />}>

                    <Route
                        index
                        element={<Dashboard />}
                    />

                    <Route
                        path="traces"
                        element={<RequestTraces />}
                    />

                    <Route
                        path="traces/:traceId"
                        element={<TraceDetails />}
                    />

                    <Route
                        path="endpoints"
                        element={
                            <ComingSoon title="Endpoint Analytics" />
                        }
                    />

                    <Route
                        path="bottlenecks"
                        element={
                            <ComingSoon title="Method Bottlenecks" />
                        }
                    />

                    <Route
                        path="queue"
                        element={
                            <ComingSoon title="Queue Monitoring" />
                        }
                    />

                    <Route
                        path="replay"
                        element={
                            <ComingSoon title="Request Replay" />
                        }
                    />

                    <Route
                        path="ai-analysis"
                        element={
                            <ComingSoon title="AI Analysis" />
                        }
                    />

                    <Route
                        path="*"
                        element={<Navigate to="/" replace />}
                    />

                </Route>

            </Routes>

        </BrowserRouter>

    );
}