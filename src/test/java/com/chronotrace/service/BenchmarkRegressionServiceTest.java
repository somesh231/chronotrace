package com.chronotrace.service;

import com.chronotrace.dto.CreateBaselineRequest;
import com.chronotrace.dto.RegressionReport;
import com.chronotrace.entity.BenchmarkBaseline;
import com.chronotrace.entity.BenchmarkRun;
import com.chronotrace.repository.BenchmarkBaselineRepository;
import com.chronotrace.repository.BenchmarkRunRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BenchmarkRegressionServiceTest {

    @Mock
    private BenchmarkBaselineRepository baselineRepository;

    @Mock
    private BenchmarkRunRepository benchmarkRepository;

    @InjectMocks
    private BenchmarkRegressionService regressionService;

    private BenchmarkRun original;

    private BenchmarkBaseline baseline;

    @BeforeEach
    void setUp() {

        original = createBenchmark(
                "original-benchmark",
                468.10,
                477.10
        );

        baseline = BenchmarkBaseline.builder()

                .baselineId("baseline-1")

                .name("Orders API Version 1.0")

                .benchmarkRun(original)

                .regressionThreshold(10.0)

                .createdAt(Instant.now())

                .build();
    }

    // Test 1: Detect a performance regression.

    @Test
    void shouldDetectPerformanceRegression() {

        BenchmarkRun current = createBenchmark(
                "current-benchmark",
                971.15,
                978.40
        );

        mockComparison(current);

        RegressionReport report = regressionService.compare(
                "baseline-1",
                "current-benchmark"
        );

        assertEquals("FAILED", report.status());

        assertEquals(2, report.violations().size());

        assertEquals(
                107.47,
                report.metrics().get(0).percentageChange(),
                0.01
        );

        assertEquals(
                514.91,
                report.metrics().get(0).allowedMaximum(),
                0.01
        );
    }

    // Test 2: Accept improved performance.

    @Test
    void shouldPassWhenPerformanceImproves() {

        BenchmarkRun current = createBenchmark(
                "current-benchmark",
                420.0,
                450.0
        );

        mockComparison(current);

        RegressionReport report = regressionService.compare(
                "baseline-1",
                "current-benchmark"
        );

        assertEquals("PASSED", report.status());

        assertTrue(report.violations().isEmpty());

        assertEquals(
                "IMPROVED",
                report.metrics().get(0).status()
        );
    }

    // Test 3: Accept a small latency increase.

    @Test
    void shouldPassWhenWithinThreshold() {

        BenchmarkRun current = createBenchmark(
                "current-benchmark",
                490.0,
                500.0
        );

        mockComparison(current);

        RegressionReport report = regressionService.compare(
                "baseline-1",
                "current-benchmark"
        );

        assertEquals("PASSED", report.status());

        assertEquals(
                "WITHIN_THRESHOLD",
                report.metrics().get(0).status()
        );
    }

    // Test 4: Fail when only P95 exceeds the threshold.

    @Test
    void shouldFailWhenP95ExceedsThreshold() {

        BenchmarkRun current = createBenchmark(
                "current-benchmark",
                480.0,
                600.0
        );

        mockComparison(current);

        RegressionReport report = regressionService.compare(
                "baseline-1",
                "current-benchmark"
        );

        assertEquals("FAILED", report.status());

        assertEquals(1, report.violations().size());

        assertTrue(
                report.violations().getFirst().contains("P95")
        );
    }

    // Test 5: Reject incompatible endpoints.

    @Test
    void shouldRejectDifferentEndpoints() {

        BenchmarkRun current = createBenchmark(
                "current-benchmark",
                500.0,
                510.0
        );

        current.setEndpoint("/api/demo/slow");

        mockComparison(current);

        RegressionReport report = regressionService.compare(
                "baseline-1",
                "current-benchmark"
        );

        assertEquals("INCONCLUSIVE", report.status());

        assertFalse(report.violations().isEmpty());
    }

    // Test 6: Reject different iteration counts.

    @Test
    void shouldRejectDifferentIterations() {

        BenchmarkRun current = createBenchmark(
                "current-benchmark",
                500.0,
                510.0
        );

        current.setIterations(50);

        mockComparison(current);

        RegressionReport report = regressionService.compare(
                "baseline-1",
                "current-benchmark"
        );

        assertEquals("INCONCLUSIVE", report.status());
    }

    // Test 7: Detect failed HTTP requests.

    @Test
    void shouldFailWhenRequestsFail() {

        BenchmarkRun current = createBenchmark(
                "current-benchmark",
                450.0,
                470.0
        );

        current.setFailedRequests(2);

        current.setSuccessfulRequests(18);

        current.setMeasuredRequests(18);

        current.setStatus("COMPLETED_WITH_ERRORS");

        mockComparison(current);

        RegressionReport report = regressionService.compare(
                "baseline-1",
                "current-benchmark"
        );

        assertEquals("FAILED", report.status());

        assertEquals(
                "Request failures detected",
                report.summary()
        );
    }

    // Test 8: Detect missing measurements.

    @Test
    void shouldReturnInconclusiveForMissingMeasurements() {

        BenchmarkRun current = createBenchmark(
                "current-benchmark",
                450.0,
                470.0
        );

        current.setMeasuredRequests(15);

        current.setStatus("COMPLETED_WITH_ERRORS");

        mockComparison(current);

        RegressionReport report = regressionService.compare(
                "baseline-1",
                "current-benchmark"
        );

        assertEquals("INCONCLUSIVE", report.status());
    }

    // Test 9: Reject a nonexistent baseline.

    @Test
    void shouldThrowExceptionWhenBaselineNotFound() {

        when(baselineRepository.findByBaselineId("invalid-id"))

                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(

                ResponseStatusException.class,

                () -> regressionService.compare(
                        "invalid-id",
                        "current-benchmark"
                )
        );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );
    }

    // Test 10: Reject an invalid regression threshold.

    @Test
    void shouldRejectInvalidThreshold() {

        CreateBaselineRequest request =
                new CreateBaselineRequest(
                        "Invalid Baseline",
                        "original-benchmark",
                        -10.0
                );

        ResponseStatusException exception = assertThrows(

                ResponseStatusException.class,

                () -> regressionService.createBaseline(request)
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        verifyNoInteractions(benchmarkRepository);
    }

    // Test 11: Reject incomplete baselines.

    @Test
    void shouldRejectIncompleteBaseline() {

        original.setMeasuredRequests(5);

        when(benchmarkRepository.findByBenchmarkId(
                "original-benchmark"
        )).thenReturn(Optional.of(original));

        CreateBaselineRequest request =
                new CreateBaselineRequest(
                        "Incomplete Baseline",
                        "original-benchmark",
                        10.0
                );

        ResponseStatusException exception = assertThrows(

                ResponseStatusException.class,

                () -> regressionService.createBaseline(request)
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        verifyNoInteractions(baselineRepository);
    }

    // Test 12: Save a valid baseline.

    @Test
    void shouldCreateValidBaseline() {

        when(benchmarkRepository.findByBenchmarkId(
                "original-benchmark"
        )).thenReturn(Optional.of(original));

        when(baselineRepository.save(
                any(BenchmarkBaseline.class)
        )).thenAnswer(invocation ->
                invocation.getArgument(0)
        );

        CreateBaselineRequest request =
                new CreateBaselineRequest(
                        "Orders Baseline",
                        "original-benchmark",
                        10.0
                );

        var response =
                regressionService.createBaseline(request);

        assertNotNull(response.baselineId());

        assertEquals("Orders Baseline", response.name());

        assertEquals(
                10.0,
                response.regressionThreshold(),
                0.001
        );

        verify(baselineRepository, times(1))
                .save(any(BenchmarkBaseline.class));
    }

    // Helper method for creating mock benchmark data.

    private BenchmarkRun createBenchmark(

            String benchmarkId,

            double average,

            double p95

    ) {

        return BenchmarkRun.builder()

                .benchmarkId(benchmarkId)

                .endpoint("/api/demo/orders")

                .requestMethod("GET")

                .iterations(20)

                .warmupRuns(3)

                .warmupFailures(0)

                .totalRequests(20)

                .successfulRequests(20)

                .failedRequests(0)

                .measuredRequests(20)

                .successRate(100.0)

                .errorRate(0.0)

                .averageLatency(average)

                .p50(average)

                .p95(p95)

                .p99(p95 + 5)

                .standardDeviation(5.0)

                .status("COMPLETED")

                .startedAt(Instant.now())

                .completedAt(Instant.now())

                .build();
    }

    private void mockComparison(BenchmarkRun current) {

        when(baselineRepository.findByBaselineId(
                "baseline-1"
        )).thenReturn(Optional.of(baseline));

        when(benchmarkRepository.findByBenchmarkId(
                current.getBenchmarkId()
        )).thenReturn(Optional.of(current));
    }
}