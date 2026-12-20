package com.chronotrace.service;

import com.chronotrace.dto.*;
import com.chronotrace.entity.BenchmarkBaseline;
import com.chronotrace.entity.BenchmarkRun;
import com.chronotrace.repository.BenchmarkBaselineRepository;
import com.chronotrace.repository.BenchmarkRunRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BenchmarkRegressionService {

    private final BenchmarkBaselineRepository baselineRepository;

    private final BenchmarkRunRepository benchmarkRepository;

    private static final int MINIMUM_ITERATIONS = 10;

    // Create a new performance baseline.

    @Transactional
    public BaselineResponse createBaseline(
            CreateBaselineRequest request
    ) {

        validateBaselineRequest(request);

        BenchmarkRun run = findBenchmark(
                request.benchmarkId()
        );

        if (!isCompleteBenchmark(run) ||
                run.getFailedRequests() > 0 ||
                run.getWarmupFailures() > 0 ||
                run.getAverageLatency() == null ||
                run.getP95() == null ||
                run.getAverageLatency() <= 0 ||
                run.getP95() <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Baseline requires at least 10 complete, "
                            + "successful measurements with positive latency"
            );
        }

        BenchmarkBaseline baseline =
                BenchmarkBaseline.builder()

                        .baselineId(
                                UUID.randomUUID().toString()
                        )

                        .name(request.name().trim())

                        .benchmarkRun(run)

                        .regressionThreshold(
                                request.regressionThreshold()
                        )

                        .createdAt(Instant.now())

                        .build();

        return convertToResponse(
                baselineRepository.save(baseline)
        );
    }

    // Retrieve saved baselines.

    @Transactional(readOnly = true)
    public List<BaselineResponse> getBaselines() {

        return baselineRepository

                .findTop100ByOrderByCreatedAtDesc()

                .stream()

                .map(this::convertToResponse)

                .toList();
    }

    // Retrieve one baseline.

    @Transactional(readOnly = true)
    public BaselineResponse getBaseline(
            String baselineId
    ) {

        return convertToResponse(
                findBaseline(baselineId)
        );
    }

    // Delete a baseline without deleting its benchmark.

    @Transactional
    public void deleteBaseline(String baselineId) {

        BenchmarkBaseline baseline =
                findBaseline(baselineId);

        baselineRepository.delete(baseline);
    }

    // Compare a saved benchmark against a baseline.

    @Transactional(readOnly = true)
    public RegressionReport compare(

            String baselineId,

            String currentBenchmarkId

    ) {

        BenchmarkBaseline baseline =
                findBaseline(baselineId);

        BenchmarkRun original =
                baseline.getBenchmarkRun();

        BenchmarkRun current =
                findBenchmark(currentBenchmarkId);

        double threshold =
                baseline.getRegressionThreshold();

        List<MetricComparison> metrics =
                new ArrayList<>();

        List<String> violations =
                new ArrayList<>();

        // Check benchmark compatibility.

        if (!Objects.equals(
                original.getEndpoint(),
                current.getEndpoint()
        ) || !Objects.equals(
                original.getRequestMethod(),
                current.getRequestMethod()
        )) {

            violations.add(
                    "Benchmark endpoints or HTTP methods differ"
            );

            return buildReport(
                    baseline,
                    current,
                    "INCONCLUSIVE",
                    "Benchmarks are not compatible",
                    metrics,
                    violations
            );
        }

        if (original.getBenchmarkId().equals(
                current.getBenchmarkId()
        )) {

            violations.add(
                    "Cannot compare a benchmark against itself"
            );

            return buildReport(
                    baseline,
                    current,
                    "INCONCLUSIVE",
                    "Select a different benchmark",
                    metrics,
                    violations
            );
        }

        if (original.getIterations() !=
                current.getIterations() ||
                original.getWarmupRuns() !=
                        current.getWarmupRuns()) {

            violations.add(
                    "Benchmark configurations differ"
            );

            return buildReport(
                    baseline,
                    current,
                    "INCONCLUSIVE",
                    "Use identical iteration and warm-up counts",
                    metrics,
                    violations
            );
        }

        // Compare statistical metrics.

        metrics.add(compareMetric(
                "AVERAGE",
                original.getAverageLatency(),
                current.getAverageLatency(),
                threshold,
                true
        ));

        metrics.add(compareMetric(
                "P50",
                original.getP50(),
                current.getP50(),
                threshold,
                false
        ));

        metrics.add(compareMetric(
                "P95",
                original.getP95(),
                current.getP95(),
                threshold,
                true
        ));

        metrics.add(compareMetric(
                "P99",
                original.getP99(),
                current.getP99(),
                threshold,
                false
        ));

        metrics.add(compareMetric(
                "STANDARD_DEVIATION",
                original.getStandardDeviation(),
                current.getStandardDeviation(),
                threshold,
                false
        ));

        // Request failures take priority.

        if (current.getFailedRequests() > 0 ||
                current.getWarmupFailures() > 0) {

            violations.add(
                    "Benchmark contains failed requests"
            );

            return buildReport(
                    baseline,
                    current,
                    "FAILED",
                    "Request failures detected",
                    metrics,
                    violations
            );
        }

        // Verify measurement completeness.

        if (!isCompleteBenchmark(original) ||
                !isCompleteBenchmark(current)) {

            violations.add(
                    "Insufficient or missing latency measurements"
            );

            return buildReport(
                    baseline,
                    current,
                    "INCONCLUSIVE",
                    "Benchmark measurements are incomplete",
                    metrics,
                    violations
            );
        }

        boolean unavailableRequiredMetric = false;

        for (MetricComparison metric : metrics) {

            if ("REGRESSED".equals(metric.status())) {

                violations.add(
                        metric.metric()
                                + " latency exceeds the allowed threshold"
                );
            }

            if (("AVERAGE".equals(metric.metric()) ||
                    "P95".equals(metric.metric())) &&
                    "UNAVAILABLE".equals(metric.status())) {

                unavailableRequiredMetric = true;
            }
        }

        if (!violations.isEmpty()) {

            return buildReport(
                    baseline,
                    current,
                    "FAILED",
                    "Performance regression detected",
                    metrics,
                    violations
            );
        }

        if (unavailableRequiredMetric) {

            violations.add(
                    "Required latency metrics are unavailable"
            );

            return buildReport(
                    baseline,
                    current,
                    "INCONCLUSIVE",
                    "Cannot evaluate required metrics",
                    metrics,
                    violations
            );
        }

        return buildReport(
                baseline,
                current,
                "PASSED",
                "Performance is within the allowed threshold",
                metrics,
                violations
        );
    }

    private MetricComparison compareMetric(

            String metric,

            Double baselineValue,

            Double currentValue,

            double threshold,

            boolean enforceThreshold

    ) {

        if (baselineValue == null ||
                currentValue == null) {

            return new MetricComparison(
                    metric,
                    baselineValue,
                    currentValue,
                    null,
                    null,
                    null,
                    "UNAVAILABLE"
            );
        }

        double absoluteChange =
                currentValue - baselineValue;

        Double percentageChange =
                baselineValue > 0
                        ? absoluteChange / baselineValue * 100
                        : null;

        Double allowedMaximum =
                enforceThreshold
                        ? baselineValue * (1 + threshold / 100)
                        : null;

        String status;

        if (enforceThreshold && baselineValue <= 0) {

            status = "UNAVAILABLE";

        } else if (enforceThreshold &&
                currentValue > allowedMaximum) {

            status = "REGRESSED";

        } else if (absoluteChange < 0) {

            status = "IMPROVED";

        } else if (absoluteChange == 0) {

            status = "UNCHANGED";

        } else if (enforceThreshold) {

            status = "WITHIN_THRESHOLD";

        } else {

            status = "INCREASED";
        }

        return new MetricComparison(

                metric,

                baselineValue,

                currentValue,

                round(absoluteChange),

                percentageChange == null
                        ? null
                        : round(percentageChange),

                allowedMaximum == null
                        ? null
                        : round(allowedMaximum),

                status

        );
    }

    private boolean isCompleteBenchmark(
            BenchmarkRun run
    ) {

        return run.getIterations() >= MINIMUM_ITERATIONS

                && run.getTotalRequests() ==
                run.getIterations()

                && run.getSuccessfulRequests() ==
                run.getIterations()

                && run.getMeasuredRequests() ==
                run.getIterations()

                && "COMPLETED".equals(run.getStatus());
    }

    private RegressionReport buildReport(

            BenchmarkBaseline baseline,

            BenchmarkRun current,

            String status,

            String summary,

            List<MetricComparison> metrics,

            List<String> violations

    ) {

        return new RegressionReport(

                baseline.getBaselineId(),

                baseline.getName(),

                baseline.getBenchmarkRun().getBenchmarkId(),

                current.getBenchmarkId(),

                current.getEndpoint(),

                baseline.getRegressionThreshold(),

                status,

                summary,

                List.copyOf(metrics),

                List.copyOf(violations),

                Instant.now()

        );
    }

    private BenchmarkRun findBenchmark(
            String benchmarkId
    ) {

        return benchmarkRepository

                .findByBenchmarkId(benchmarkId)

                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Benchmark not found"
                        )
                );
    }

    private BenchmarkBaseline findBaseline(
            String baselineId
    ) {

        return baselineRepository

                .findByBaselineId(baselineId)

                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Baseline not found"
                        )
                );
    }

    private BaselineResponse convertToResponse(
            BenchmarkBaseline baseline
    ) {

        BenchmarkRun run = baseline.getBenchmarkRun();

        return new BaselineResponse(

                baseline.getBaselineId(),

                baseline.getName(),

                run.getBenchmarkId(),

                run.getEndpoint(),

                run.getRequestMethod(),

                baseline.getRegressionThreshold(),

                run.getAverageLatency(),

                run.getP95(),

                run.getP99(),

                baseline.getCreatedAt()

        );
    }

    private void validateBaselineRequest(
            CreateBaselineRequest request
    ) {

        if (request == null ||
                request.name() == null ||
                request.name().isBlank() ||
                request.name().length() > 255 ||
                request.benchmarkId() == null ||
                request.benchmarkId().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid name and benchmark ID are required"
            );
        }

        if (!Double.isFinite(
                request.regressionThreshold()
        ) || request.regressionThreshold() < 0 ||
                request.regressionThreshold() > 100) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Regression threshold must be between 0 and 100"
            );
        }
    }

    private double round(double value) {

        return Math.round(value * 100.0) / 100.0;
    }
}