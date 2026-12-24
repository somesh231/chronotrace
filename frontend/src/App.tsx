import {
    BrowserRouter,
    Routes,
    Route,
    Navigate
} from "react-router-dom";

import DashboardLayout from "./layouts/DashboardLayout";

import Dashboard from "./pages/Dashboard";
import RequestTraces from "./pages/RequestTraces";
import TraceDetails from "./pages/TraceDetails";
import Endpoints from "./pages/Endpoints";
import Bottlenecks from "./pages/Bottlenecks";
import QueueMonitor from "./pages/QueueMonitor";
import Replay from "./pages/Replay";
import Benchmarks from "./pages/Benchmarks";
import AIAnalysis from "./pages/AIAnalysis";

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
                        element={<Endpoints />}
                    />

                    <Route
                        path="bottlenecks"
                        element={<Bottlenecks />}
                    />

                    <Route
                        path="queue"
                        element={<QueueMonitor />}
                    />

                    <Route
                        path="replay"
                        element={<Replay />}
                    />

                    <Route
                        path="benchmarks"
                        element={<Benchmarks />}
                    />

                    <Route
                        path="ai-analysis"
                        element={<AIAnalysis />}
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