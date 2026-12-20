package com.chronotrace.service.ai;

import com.chronotrace.dto.BaselineResponse;
import com.chronotrace.dto.BenchmarkResponse;
import com.chronotrace.dto.BenchmarkSample;
import com.chronotrace.dto.RegressionReport;

import com.chronotrace.dto.ai.BenchmarkEvidence;
import com.chronotrace.dto.ai.MethodEvidence;
import com.chronotrace.dto.ai.MethodRegression;
import com.chronotrace.dto.ai.RootCauseReport;
import com.chronotrace.dto.ai.TraceEvidence;

import com.chronotrace.service.BenchmarkHistoryService;
import com.chronotrace.service.BenchmarkRegressionService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RootCauseAnalysisService {

    private final EvidenceCollectionService evidenceCollectionService;

    private final BenchmarkHistoryService benchmarkHistoryService;

    private final BenchmarkRegressionService benchmarkRegressionService;

    private static final double MINIMUM_TRACE_COVERAGE = 70.0;

    private static final double HIGH_EVIDENCE_COVERAGE = 90.0;

    private static final int MINIMUM_ANALYSED_SAMPLES = 10;

    private static final double MINIMUM_METHOD_CHANGE = 5.0;


    public RootCauseReport analyseRegression(

            String baselineId,

            String currentBenchmarkId

    ) {

        // Step 1: Retrieve the saved baseline.

        BaselineResponse baseline =
                benchmarkRegressionService.getBaseline(baselineId);


        // Step 2: Execute the existing regression comparison.

        RegressionReport regressionReport =
                benchmarkRegressionService.compare(

                        baselineId,

                        currentBenchmarkId

                );


        // Step 3: Retrieve both benchmark reports.

        BenchmarkResponse baselineBenchmark =
                benchmarkHistoryService.getBenchmark(

                        baseline.benchmarkId()

                );

        BenchmarkResponse currentBenchmark =
                benchmarkHistoryService.getBenchmark(

                        currentBenchmarkId

                );


        // Step 4: Collect evidence from both benchmarks.

        BenchmarkEvidence baselineEvidence =
                collectBenchmarkEvidence(baselineBenchmark);

        BenchmarkEvidence currentEvidence =
                collectBenchmarkEvidence(currentBenchmark);


        // Step 5: Calculate overall latency changes.

        Double baselineAverage =
                baselineBenchmark.statistics().average();

        Double currentAverage =
                currentBenchmark.statistics().average();

        Double additionalLatency =
                calculateDifference(
                        baselineAverage,
                        currentAverage
                );

        Double regressionPercentage =
                calculatePercentageChange(
                        baselineAverage,
                        currentAverage
                );


        // Step 6: Evaluate evidence quality.

        String evidenceQuality = determineEvidenceQuality(

                baselineEvidence,

                currentEvidence

        );


        List<String> findings = new ArrayList<>();

        List<String> recommendations = new ArrayList<>();

        List<MethodRegression> methodRegressions = List.of();

        MethodRegression primaryCandidate = null;

        String analysisStatus;


        // Step 7: Validate benchmark compatibility.

        if ("INCONCLUSIVE".equals(regressionReport.status())) {

            analysisStatus = "INCONCLUSIVE";

            findings.add(regressionReport.summary());

            findings.addAll(regressionReport.violations());

            recommendations.add(
                    "Repeat both benchmarks using compatible configurations "
                            + "and complete measurements."
            );

        } else if (hasRequestFailures(currentBenchmark)) {

            analysisStatus = "REQUEST_FAILURE_DETECTED";

            findings.add(
                    "The current benchmark contains failed requests "
                            + "or failed warm-up executions."
            );

            recommendations.add(
                    "Investigate HTTP errors and failed method traces "
                            + "before analysing latency regressions."
            );

        } else if ("LOW".equals(evidenceQuality)) {

            analysisStatus = "INSUFFICIENT_EVIDENCE";

            findings.add(
                    "There are insufficient usable method traces "
                            + "for reliable comparison."
            );

            recommendations.add(
                    "Generate new benchmarks and verify that method "
                            + "traces are being persisted successfully."
            );

        } else {

            // Step 8: Compare method-level execution evidence.

            Double analysedLatencyDifference =
                    calculateDifference(

                            baselineEvidence.analysedAverageLatency(),

                            currentEvidence.analysedAverageLatency()

                    );

            methodRegressions = compareMethods(

                    baselineEvidence,

                    currentEvidence,

                    analysedLatencyDifference

            );


            if ("PASSED".equals(regressionReport.status())) {

                analysisStatus = "NO_THRESHOLD_REGRESSION";

                findings.add(
                        "The benchmark is within the configured "
                                + "performance regression threshold."
                );

                recommendations.add(
                        "Continue monitoring performance using "
                                + "the existing baseline."
                );

            } else if (additionalLatency != null
                    && additionalLatency > 0
                    && analysedLatencyDifference != null
                    && analysedLatencyDifference > 0) {

                primaryCandidate = methodRegressions.stream()

                        .filter(method ->
                                method.additionalExecutionTime()
                                        >= MINIMUM_METHOD_CHANGE
                        )

                        .findFirst()

                        .orElse(null);


                if (primaryCandidate != null) {

                    analysisStatus = "CANDIDATE_IDENTIFIED";

                    findings.add(

                            primaryCandidate.className()

                                    + "."

                                    + primaryCandidate.methodName()

                                    + " has the largest observed increase "
                                    + "in average exclusive execution time."

                    );

                    findings.add(

                            "Additional method execution time: "

                                    + primaryCandidate.additionalExecutionTime()

                                    + " ms per analysed request."

                    );

                    if (primaryCandidate
                            .regressionContributionPercentage() != null) {

                        findings.add(

                                "Estimated contribution to analysed "
                                        + "request latency increase: "

                                        + primaryCandidate
                                        .regressionContributionPercentage()

                                        + "%."

                        );
                    }

                    recommendations.addAll(

                            generateRecommendations(primaryCandidate)

                    );

                } else {

                    analysisStatus = "CAUSE_NOT_IDENTIFIED";

                    findings.add(
                            "No captured method exceeds the configured "
                                    + "minimum latency increase."
                    );

                    recommendations.add(
                            "Investigate uninstrumented operations, "
                                    + "framework overhead and external dependencies."
                    );
                }

            } else {

                analysisStatus = "CAUSE_NOT_IDENTIFIED";

                findings.add(
                        "The regression cannot be explained by an "
                                + "increase in average analysed request latency."
                );

                recommendations.add(
                        "Investigate individual slow requests and "
                                + "tail-latency measurements such as P95."
                );
            }
        }


        // Step 9: Include evidence quality warnings.

        if (!"HIGH".equals(evidenceQuality)) {

            findings.add(
                    "Analysis is based on partial or insufficient "
                            + "method-level evidence."
            );
        }

        findings.addAll(baselineEvidence.warnings());

        findings.addAll(currentEvidence.warnings());

        findings.add(
                "Method-level correlation identifies potential causes, "
                        + "not proof of the underlying source-code defect."
        );


        // Step 10: Return the final analysis report.

        return new RootCauseReport(

                UUID.randomUUID().toString(),

                baselineId,

                baseline.name(),

                currentBenchmark.endpoint(),

                regressionReport.status(),

                analysisStatus,

                evidenceQuality,

                baselineAverage,

                currentAverage,

                additionalLatency,

                regressionPercentage,

                primaryCandidate,

                methodRegressions,

                baselineEvidence,

                currentEvidence,

                List.copyOf(findings),

                List.copyOf(recommendations),

                Instant.now()

        );
    }


    private BenchmarkEvidence collectBenchmarkEvidence(

            BenchmarkResponse benchmark

    ) {

        Map<MethodKey, MethodAccumulator> methodMap =
                new HashMap<>();

        Set<String> processedTraceIds =
                new HashSet<>();

        List<String> warnings =
                new ArrayList<>();

        int analysedSamples = 0;

        int successfulSamples = 0;

        long totalAnalysedLatency = 0;


        for (BenchmarkSample sample : benchmark.samples()) {

            if (!sample.successful()) {

                continue;
            }

            successfulSamples++;


            if (sample.traceId() == null
                    || sample.executionTime() == null) {

                continue;
            }


            if (!processedTraceIds.add(sample.traceId())) {

                continue;
            }


            TraceEvidence evidence;

            try {

                evidence = evidenceCollectionService.collectEvidence(

                        sample.traceId()

                );

            } catch (ResponseStatusException exception) {

                if (exception.getStatusCode()
                        .equals(HttpStatus.NOT_FOUND)) {

                    continue;
                }

                throw exception;
            }


            // Reject missing or unreliable method evidence.

            if (!isUsableEvidence(evidence, benchmark, sample)) {

                continue;
            }


            analysedSamples++;

            totalAnalysedLatency +=
                    evidence.totalExecutionTime();


            for (MethodEvidence method : evidence.methods()) {

                MethodKey key = new MethodKey(

                        method.className(),

                        method.methodName()

                );

                MethodAccumulator accumulator =
                        methodMap.computeIfAbsent(

                                key,

                                ignored -> new MethodAccumulator()

                        );


                accumulator.invocationCount +=
                        method.invocationCount();

                accumulator.totalInclusiveTime +=
                        method.totalInclusiveTime();

                accumulator.totalExclusiveTime +=
                        method.totalExclusiveTime();

                accumulator.failedInvocations +=
                        method.failedInvocations();

                accumulator.maximumExecutionTime = Math.max(

                        accumulator.maximumExecutionTime,

                        method.maximumExecutionTime()

                );
            }
        }


        List<MethodEvidence> methods =
                new ArrayList<>();

        final long analysedLatency = totalAnalysedLatency;


        methodMap.forEach((key, accumulator) -> {

            methods.add(new MethodEvidence(

                    key.className(),

                    key.methodName(),

                    accumulator.invocationCount,

                    accumulator.totalInclusiveTime,

                    accumulator.totalExclusiveTime,

                    round(

                            (double) accumulator.totalInclusiveTime
                                    / accumulator.invocationCount

                    ),

                    round(

                            (double) accumulator.totalExclusiveTime
                                    / accumulator.invocationCount

                    ),

                    accumulator.maximumExecutionTime,

                    accumulator.failedInvocations,

                    calculatePercentage(

                            accumulator.totalExclusiveTime,

                            analysedLatency

                    )

            ));
        });


        methods.sort(

                Comparator.comparingLong(

                        MethodEvidence::totalExclusiveTime

                ).reversed()

        );


        int skippedSamples =
                benchmark.samples().size() - analysedSamples;


        double evidenceCoverage = calculatePercentage(

                analysedSamples,

                benchmark.iterations()

        );


        if (skippedSamples > 0) {

            warnings.add(

                    "Benchmark "

                            + benchmark.benchmarkId()

                            + ": "

                            + skippedSamples

                            + " samples were excluded because they failed "
                            + "or contained missing, duplicate or "
                            + "unreliable trace evidence."

            );
        }


        Double analysedAverageLatency = analysedSamples == 0

                ? null

                : (double) totalAnalysedLatency / analysedSamples;


        return new BenchmarkEvidence(

                benchmark.benchmarkId(),

                benchmark.endpoint(),

                benchmark.samples().size(),

                successfulSamples,

                analysedSamples,

                skippedSamples,

                evidenceCoverage,

                benchmark.statistics().average(),

                analysedAverageLatency,

                List.copyOf(methods),

                List.copyOf(warnings)

        );
    }


    private boolean isUsableEvidence(

            TraceEvidence evidence,

            BenchmarkResponse benchmark,

            BenchmarkSample sample

    ) {

        if (evidence.failed()

                || evidence.totalSpans() == 0

                || evidence.methods().isEmpty()

                || evidence.totalExecutionTime() <= 0

                || !benchmark.endpoint().equals(
                evidence.requestUri()
        )

                || !benchmark.requestMethod().equals(
                evidence.requestMethod()
        )

                || evidence.totalExecutionTime()
                != sample.executionTime()

                || evidence.traceCoveragePercentage()
                < MINIMUM_TRACE_COVERAGE

                || evidence.traceCoveragePercentage() > 100.0) {

            return false;
        }


        return evidence.findings().stream()

                .noneMatch(finding ->

                        "MISSING_PARENT_SPANS".equals(finding.type())

                                || "INCONSISTENT_TRACE_TIMING".equals(
                                finding.type()
                        )

                );
    }


    private List<MethodRegression> compareMethods(

            BenchmarkEvidence baseline,

            BenchmarkEvidence current,

            Double additionalRequestLatency

    ) {

        Map<MethodKey, MethodEvidence> baselineMethods =
                createMethodMap(baseline.methods());

        Map<MethodKey, MethodEvidence> currentMethods =
                createMethodMap(current.methods());


        Set<MethodKey> allMethods =
                new HashSet<>(baselineMethods.keySet());

        allMethods.addAll(currentMethods.keySet());


        List<MethodRegression> results =
                new ArrayList<>();


        for (MethodKey key : allMethods) {

            MethodEvidence baselineMethod =
                    baselineMethods.get(key);

            MethodEvidence currentMethod =
                    currentMethods.get(key);


            double baselineExclusive = baselineMethod == null

                    ? 0.0

                    : (double) baselineMethod.totalExclusiveTime()
                    / baseline.analysedSamples();


            double currentExclusive = currentMethod == null

                    ? 0.0

                    : (double) currentMethod.totalExclusiveTime()
                    / current.analysedSamples();


            double baselineCalls = baselineMethod == null

                    ? 0.0

                    : (double) baselineMethod.invocationCount()
                    / baseline.analysedSamples();


            double currentCalls = currentMethod == null

                    ? 0.0

                    : (double) currentMethod.invocationCount()
                    / current.analysedSamples();


            double difference =
                    currentExclusive - baselineExclusive;


            Double percentageChange =
                    calculatePercentageChange(

                            baselineExclusive,

                            currentExclusive

                    );


            Double contribution =

                    additionalRequestLatency != null

                            && additionalRequestLatency > 0

                            ? round(
                            difference
                                    / additionalRequestLatency
                                    * 100
                    )

                            : null;


            String status;

            String observation;


            if (baselineMethod == null) {

                status = "ADDED";

                observation =
                        "Method was captured only in the current benchmark.";

            } else if (currentMethod == null) {

                status = "REMOVED";

                observation =
                        "Method was captured only in the baseline benchmark.";

            } else if (difference >= MINIMUM_METHOD_CHANGE) {

                status = "REGRESSED";

                observation =
                        "Average exclusive execution time increased.";

            } else if (difference <= -MINIMUM_METHOD_CHANGE) {

                status = "IMPROVED";

                observation =
                        "Average exclusive execution time decreased.";

            } else {

                status = "STABLE";

                observation =
                        "Execution time change is below the configured "
                                + "minimum difference.";
            }


            results.add(new MethodRegression(

                    key.className(),

                    key.methodName(),

                    round(baselineCalls),

                    round(currentCalls),

                    round(baselineExclusive),

                    round(currentExclusive),

                    round(difference),

                    percentageChange,

                    contribution,

                    status,

                    observation

            ));
        }


        results.sort(

                Comparator.comparingDouble(

                                MethodRegression::additionalExecutionTime

                        ).reversed()

                        .thenComparing(MethodRegression::className)

                        .thenComparing(MethodRegression::methodName)

        );


        return List.copyOf(results);
    }


    private Map<MethodKey, MethodEvidence> createMethodMap(

            List<MethodEvidence> methods

    ) {

        Map<MethodKey, MethodEvidence> result =
                new HashMap<>();

        for (MethodEvidence method : methods) {

            result.put(

                    new MethodKey(

                            method.className(),

                            method.methodName()

                    ),

                    method

            );
        }

        return result;
    }


    private String determineEvidenceQuality(

            BenchmarkEvidence baseline,

            BenchmarkEvidence current

    ) {

        if (baseline.analysedSamples()
                < MINIMUM_ANALYSED_SAMPLES

                || current.analysedSamples()
                < MINIMUM_ANALYSED_SAMPLES

                || baseline.evidenceCoveragePercentage()
                < MINIMUM_TRACE_COVERAGE

                || current.evidenceCoveragePercentage()
                < MINIMUM_TRACE_COVERAGE) {

            return "LOW";
        }


        if (baseline.evidenceCoveragePercentage()
                >= HIGH_EVIDENCE_COVERAGE

                && current.evidenceCoveragePercentage()
                >= HIGH_EVIDENCE_COVERAGE) {

            return "HIGH";
        }


        return "MEDIUM";
    }


    private boolean hasRequestFailures(

            BenchmarkResponse benchmark

    ) {

        return benchmark.statistics().failedRequests() > 0

                || benchmark.warmupFailures() > 0;
    }


    private List<String> generateRecommendations(

            MethodRegression candidate

    ) {

        List<String> recommendations =
                new ArrayList<>();


        recommendations.add(

                "Inspect the implementation of "

                        + candidate.className()

                        + "."

                        + candidate.methodName()

                        + " and compare recent code changes."

        );


        if (candidate.currentAverageCallsPerRequest()

                > candidate.baselineAverageCallsPerRequest()) {

            recommendations.add(
                    "Investigate the increased method invocation count "
                            + "and check for redundant processing."
            );
        }


        recommendations.add(
                "Use VisualVM or Java Flight Recorder to investigate "
                        + "CPU usage, blocking operations and thread waits."
        );

        recommendations.add(
                "Check whether the method performs database queries, "
                        + "network requests or artificial delays. "
                        + "Verify these possibilities using source code "
                        + "and profiling evidence."
        );

        recommendations.add(
                "Repeat the benchmark after optimization using "
                        + "the same iteration and warm-up configuration."
        );


        return recommendations;
    }


    private Double calculateDifference(

            Double baseline,

            Double current

    ) {

        if (baseline == null || current == null) {

            return null;
        }

        return round(current - baseline);
    }


    private Double calculatePercentageChange(

            Double baseline,

            Double current

    ) {

        if (baseline == null
                || current == null
                || baseline <= 0) {

            return null;
        }

        return round(

                ((current - baseline) / baseline) * 100

        );
    }


    private double calculatePercentage(

            long value,

            long total

    ) {

        if (total <= 0) {

            return 0.0;
        }

        return round(

                ((double) value / total) * 100

        );
    }


    private double round(double value) {

        return Math.round(value * 100.0) / 100.0;
    }


    private record MethodKey(

            String className,

            String methodName

    ) {
    }


    private static class MethodAccumulator {

        private int invocationCount;

        private long totalInclusiveTime;

        private long totalExclusiveTime;

        private long maximumExecutionTime;

        private int failedInvocations;
    }
}