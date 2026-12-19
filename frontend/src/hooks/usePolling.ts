import {
    useEffect,
    useState
} from 'react';

export function usePolling<T>(
    fetcher: (signal: AbortSignal) => Promise<T>,
    intervalMs: number = 0
) {

    const [data, setData] = useState<T | null>(null);

    const [loading, setLoading] = useState(true);

    const [error, setError] =
        useState<string | null>(null);

    const [lastUpdated, setLastUpdated] =
        useState<Date | null>(null);

    const [refreshKey, setRefreshKey] = useState(0);

    useEffect(() => {

        const controller = new AbortController();

        let timer: ReturnType<typeof setTimeout>;

        const loadData = async () => {

            try {

                const result = await fetcher(
                    controller.signal
                );

                if (!controller.signal.aborted) {

                    setData(result);
                    setError(null);
                    setLastUpdated(new Date());

                }

            } catch (err) {

                if (!controller.signal.aborted) {

                    setError(
                        err instanceof Error
                            ? err.message
                            : 'Unable to fetch data'
                    );

                }

            } finally {

                if (!controller.signal.aborted) {

                    setLoading(false);

                    if (intervalMs > 0) {

                        timer = setTimeout(
                            loadData,
                            intervalMs
                        );

                    }

                }

            }

        };

        setLoading(true);

        void loadData();

        return () => {

            controller.abort();

            clearTimeout(timer);

        };

    }, [fetcher, intervalMs, refreshKey]);

    const refresh = () => {
        setRefreshKey(previous => previous + 1);
    };

    return {
        data,
        loading,
        error,
        lastUpdated,
        refresh
    };
}