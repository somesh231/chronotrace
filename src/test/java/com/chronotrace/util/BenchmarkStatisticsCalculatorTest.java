package com.chronotrace.util;

import com.chronotrace.dto.BenchmarkSample;
import com.chronotrace.dto.BenchmarkStatistics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BenchmarkStatisticsCalculatorTest {

    private BenchmarkSample sample(
            int iteration,
            long executionTime
    ) {

        return new BenchmarkSample(

                iteration,

                executionTime,

                200,

                true,

                "trace-" + iteration,

                null

        );
    }

    @Test
    void shouldCalculateAverageMinimumAndMaximum() {

        List<BenchmarkSample> samples = List.of(

                sample(1, 100),

                sample(2, 200),

                sample(3, 300),

                sample(4, 400),

                sample(5, 500)

        );

        BenchmarkStatistics result =
                BenchmarkStatisticsCalculator.calculate(
                        samples
                );

        assertEquals(5, result.totalRequests());

        assertEquals(5, result.successfulRequests());

        assertEquals(5, result.measuredRequests());

        assertEquals(300.0, result.average(), 0.01);

        assertEquals(100L, result.minimum());

        assertEquals(500L, result.maximum());
    }

    @Test
    void shouldCalculatePercentiles() {

        List<BenchmarkSample> samples = List.of(

                sample(1, 100),

                sample(2, 200),

                sample(3, 300),

                sample(4, 400),

                sample(5, 500)

        );

        BenchmarkStatistics result =
                BenchmarkStatisticsCalculator.calculate(
                        samples
                );

        assertEquals(300.0, result.p50(), 0.01);

        assertEquals(480.0, result.p95(), 0.01);

        assertEquals(496.0, result.p99(), 0.01);
    }

    @Test
    void shouldCalculateStandardDeviation() {

        List<BenchmarkSample> samples = List.of(

                sample(1, 100),

                sample(2, 200),

                sample(3, 300),

                sample(4, 400),

                sample(5, 500)

        );

        BenchmarkStatistics result =
                BenchmarkStatisticsCalculator.calculate(
                        samples
                );

        assertEquals(
                141.421,
                result.standardDeviation(),
                0.01
        );
    }

    @Test
    void shouldCalculateSuccessAndErrorRates() {

        List<BenchmarkSample> samples = List.of(

                sample(1, 100),

                sample(2, 200),

                new BenchmarkSample(
                        3,
                        500L,
                        500,
                        false,
                        "failed-trace",
                        "Internal Server Error"
                )

        );

        BenchmarkStatistics result =
                BenchmarkStatisticsCalculator.calculate(
                        samples
                );

        assertEquals(3, result.totalRequests());

        assertEquals(2, result.successfulRequests());

        assertEquals(1, result.failedRequests());

        assertEquals(2, result.measuredRequests());

        assertEquals(66.666, result.successRate(), 0.01);

        assertEquals(33.333, result.errorRate(), 0.01);

        assertEquals(150.0, result.average(), 0.01);
    }

    @Test
    void shouldHandleEmptySamples() {

        BenchmarkStatistics result =
                BenchmarkStatisticsCalculator.calculate(
                        List.of()
                );

        assertEquals(0, result.totalRequests());

        assertEquals(0, result.measuredRequests());

        assertNull(result.average());

        assertNull(result.p95());

        assertNull(result.standardDeviation());
    }

    @Test
    void shouldHandleSingleSample() {

        BenchmarkStatistics result =
                BenchmarkStatisticsCalculator.calculate(
                        List.of(sample(1, 450))
                );

        assertEquals(450.0, result.average(), 0.01);

        assertEquals(450.0, result.p50(), 0.01);

        assertEquals(450.0, result.p95(), 0.01);

        assertEquals(450.0, result.p99(), 0.01);

        assertEquals(
                0.0,
                result.standardDeviation(),
                0.01
        );
    }

    @Test
    void shouldHandleAllFailedRequests() {

        List<BenchmarkSample> samples = List.of(

                new BenchmarkSample(
                        1,
                        null,
                        null,
                        false,
                        null,
                        "Connection timeout"
                )

        );

        BenchmarkStatistics result =
                BenchmarkStatisticsCalculator.calculate(
                        samples
                );

        assertEquals(1, result.failedRequests());

        assertEquals(100.0, result.errorRate(), 0.01);

        assertEquals(0, result.measuredRequests());

        assertNull(result.average());

        assertNull(result.p95());
    }

    @Test
    void shouldRejectNegativeExecutionTime() {

        assertThrows(

                IllegalArgumentException.class,

                () -> sample(1, -100)

        );
    }

    @Test
    void shouldHandleUnsortedSamples() {

        List<BenchmarkSample> samples = List.of(

                sample(1, 500),

                sample(2, 100),

                sample(3, 400),

                sample(4, 200),

                sample(5, 300)

        );

        BenchmarkStatistics result =
                BenchmarkStatisticsCalculator.calculate(
                        samples
                );

        assertEquals(100L, result.minimum());

        assertEquals(500L, result.maximum());

        assertEquals(300.0, result.p50(), 0.01);
    }
}