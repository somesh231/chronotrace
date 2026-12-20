package com.chronotrace.service.ai;

import com.chronotrace.dto.ai.EvidenceFinding;
import com.chronotrace.dto.ai.MethodEvidence;
import com.chronotrace.dto.ai.TraceEvidence;

import com.chronotrace.entity.MethodTrace;
import com.chronotrace.entity.RequestTrace;

import com.chronotrace.repository.MethodTraceRepository;
import com.chronotrace.repository.RequestTraceRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EvidenceCollectionService {

    private final RequestTraceRepository requestTraceRepository;

    private final MethodTraceRepository methodTraceRepository;

    private static final double HIGH_BOTTLENECK_THRESHOLD = 50.0;

    private static final double MEDIUM_BOTTLENECK_THRESHOLD = 25.0;

    private static final double LOW_COVERAGE_THRESHOLD = 70.0;


    public TraceEvidence collectEvidence(String traceId) {

        // Step 1: Retrieve the original request.

        RequestTrace requestTrace = requestTraceRepository

                .findByTraceId(traceId)

                .orElseThrow(() -> new ResponseStatusException(

                        HttpStatus.NOT_FOUND,

                        "Request trace not found: " + traceId

                ));


        // Step 2: Retrieve captured method spans.

        List<MethodTrace> allSpans = methodTraceRepository

                .findByTraceIdOrderByStartTimeAsc(traceId);


        // Exclude legacy records without span IDs.

        List<MethodTrace> spans = allSpans.stream()

                .filter(span -> span.getSpanId() != null)

                .toList();


        // Step 3: Calculate direct child execution times.

        Map<String, Long> childExecutionTimes =
                calculateChildExecutionTimes(spans);


        // Step 4: Aggregate method-level evidence.

        List<MethodEvidence> methods = aggregateMethods(

                spans,

                childExecutionTimes,

                requestTrace.getExecutionTime()

        );


        // Step 5: Identify the largest captured bottleneck.

        MethodEvidence topBottleneck = methods.isEmpty()

                ? null

                : methods.getFirst();


        // Step 6: Calculate request-level metrics.

        int maximumDepth = spans.stream()

                .map(MethodTrace::getDepth)

                .filter(Objects::nonNull)

                .mapToInt(Integer::intValue)

                .max()

                .orElse(0);


        int failedSpans = (int) spans.stream()

                .filter(MethodTrace::isFailed)

                .count();


        long attributedExecutionTime = methods.stream()

                .mapToLong(MethodEvidence::totalExclusiveTime)

                .sum();


        long unattributedExecutionTime = Math.max(

                requestTrace.getExecutionTime()
                        - attributedExecutionTime,

                0

        );


        double traceCoveragePercentage = calculatePercentage(

                attributedExecutionTime,

                requestTrace.getExecutionTime()

        );


        // Step 7: Generate deterministic findings.

        List<EvidenceFinding> findings = generateFindings(

                requestTrace,

                spans,

                methods,

                topBottleneck,

                traceCoveragePercentage,

                failedSpans

        );


        // Step 8: Return the complete evidence object.

        return new TraceEvidence(

                requestTrace.getTraceId(),

                requestTrace.getRequestMethod(),

                requestTrace.getRequestUri(),

                requestTrace.getResponseStatus(),

                requestTrace.getExecutionTime(),

                requestTrace.isSlowRequest(),

                requestTrace.isFailed(),

                requestTrace.getErrorMessage(),

                requestTrace.getTimestamp(),

                spans.size(),

                methods.size(),

                maximumDepth,

                failedSpans,

                attributedExecutionTime,

                unattributedExecutionTime,

                traceCoveragePercentage,

                topBottleneck,

                methods,

                findings

        );
    }


    private Map<String, Long> calculateChildExecutionTimes(

            List<MethodTrace> spans

    ) {

        Map<String, Long> childExecutionTimes =
                new HashMap<>();

        for (MethodTrace span : spans) {

            String parentSpanId = span.getParentSpanId();

            if (parentSpanId != null) {

                childExecutionTimes.merge(

                        parentSpanId,

                        span.getExecutionTime(),

                        Long::sum

                );
            }
        }

        return childExecutionTimes;
    }


    private List<MethodEvidence> aggregateMethods(

            List<MethodTrace> spans,

            Map<String, Long> childExecutionTimes,

            long requestExecutionTime

    ) {

        Map<MethodKey, MethodAccumulator> methodMap =
                new HashMap<>();


        for (MethodTrace span : spans) {

            MethodKey key = new MethodKey(

                    span.getClassName(),

                    span.getMethodName()

            );


            long childTime = childExecutionTimes.getOrDefault(

                    span.getSpanId(),

                    0L

            );


            long exclusiveTime = Math.max(

                    span.getExecutionTime() - childTime,

                    0

            );


            MethodAccumulator accumulator =

                    methodMap.computeIfAbsent(

                            key,

                            ignored -> new MethodAccumulator()

                    );


            accumulator.invocationCount++;

            accumulator.totalInclusiveTime +=
                    span.getExecutionTime();

            accumulator.totalExclusiveTime +=
                    exclusiveTime;

            accumulator.maximumExecutionTime = Math.max(

                    accumulator.maximumExecutionTime,

                    span.getExecutionTime()

            );


            if (span.isFailed()) {

                accumulator.failedInvocations++;
            }
        }


        List<MethodEvidence> evidenceList =
                new ArrayList<>();


        methodMap.forEach((key, accumulator) -> {

            MethodEvidence evidence = new MethodEvidence(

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

                            requestExecutionTime

                    )

            );

            evidenceList.add(evidence);

        });


        evidenceList.sort(

                Comparator.comparingLong(

                        MethodEvidence::totalExclusiveTime

                ).reversed()

        );


        return List.copyOf(evidenceList);
    }


    private List<EvidenceFinding> generateFindings(

            RequestTrace requestTrace,

            List<MethodTrace> spans,

            List<MethodEvidence> methods,

            MethodEvidence topBottleneck,

            double traceCoveragePercentage,

            int failedSpans

    ) {

        List<EvidenceFinding> findings =
                new ArrayList<>();


        // Finding 1: Request failure.

        if (requestTrace.isFailed()) {

            findings.add(new EvidenceFinding(

                    "REQUEST_FAILURE",

                    "HIGH",

                    "The HTTP request failed.",

                    "HTTP status: "
                            + requestTrace.getResponseStatus()

            ));
        }


        // Finding 2: Slow request.

        if (requestTrace.isSlowRequest()) {

            findings.add(new EvidenceFinding(

                    "SLOW_REQUEST",

                    "MEDIUM",

                    "Request exceeded the configured slow-request threshold.",

                    "Execution time: "
                            + requestTrace.getExecutionTime()
                            + " ms"

            ));
        }


        // Finding 3: Missing method spans.

        if (spans.isEmpty()) {

            findings.add(new EvidenceFinding(

                    "MISSING_METHOD_TRACES",

                    "WARNING",

                    "No method-level execution evidence is available.",

                    "Captured spans: 0. The request may be uninstrumented, "
                            + "historical, or not fully persisted yet."

            ));

            return List.copyOf(findings);
        }


        // Finding 4: Low trace coverage.

        if (traceCoveragePercentage < LOW_COVERAGE_THRESHOLD) {

            findings.add(new EvidenceFinding(

                    "LOW_TRACE_COVERAGE",

                    "WARNING",

                    "A significant portion of request time is not attributed "
                            + "to captured methods.",

                    "Estimated trace coverage: "
                            + traceCoveragePercentage
                            + "%"

            ));
        }


        // Finding 5: Possible inconsistent span timings.

        if (traceCoveragePercentage > 100.0) {

            findings.add(new EvidenceFinding(

                    "INCONSISTENT_TRACE_TIMING",

                    "WARNING",

                    "Attributed method execution time exceeds request duration.",

                    "Coverage: "
                            + traceCoveragePercentage
                            + "%. Check overlapping or incomplete spans."

            ));
        }


        // Finding 6: Missing parent spans.

        var capturedSpanIds = spans.stream()

                .map(MethodTrace::getSpanId)

                .collect(java.util.stream.Collectors.toSet());


        long orphanSpans = spans.stream()

                .filter(span -> span.getParentSpanId() != null)

                .filter(span -> !capturedSpanIds.contains(

                        span.getParentSpanId()

                ))

                .count();


        if (orphanSpans > 0) {

            findings.add(new EvidenceFinding(

                    "MISSING_PARENT_SPANS",

                    "WARNING",

                    "Some captured spans have missing parent spans.",

                    "Orphan spans: " + orphanSpans

            ));
        }


        // Finding 7: Potential dominant method.

        if (topBottleneck != null
                && requestTrace.getExecutionTime() > 0
                && topBottleneck.totalExclusiveTime() > 0
                && topBottleneck.percentageOfRequestTime()
                >= MEDIUM_BOTTLENECK_THRESHOLD) {

            String severity =

                    requestTrace.isSlowRequest()

                            && topBottleneck.percentageOfRequestTime()
                            >= HIGH_BOTTLENECK_THRESHOLD

                            ? "HIGH"

                            : "MEDIUM";


            findings.add(new EvidenceFinding(

                    "METHOD_BOTTLENECK",

                    severity,

                    "A captured method accounts for a large portion "
                            + "of request execution time.",

                    topBottleneck.className()

                            + "."

                            + topBottleneck.methodName()

                            + " consumed approximately "

                            + topBottleneck.percentageOfRequestTime()

                            + "% of request duration."

            ));
        }


        // Finding 8: Failed method executions.

        if (failedSpans > 0) {

            findings.add(new EvidenceFinding(

                    "METHOD_FAILURES",

                    "HIGH",

                    "One or more captured method executions failed.",

                    "Failed spans: " + failedSpans

            ));
        }


        // Finding 9: Frequently invoked methods.

        for (MethodEvidence method : methods) {

            if (method.invocationCount() >= 10) {

                findings.add(new EvidenceFinding(

                        "REPEATED_METHOD_INVOCATION",

                        "INFO",

                        "A method was invoked repeatedly during one request.",

                        method.className()

                                + "."

                                + method.methodName()

                                + " was invoked "

                                + method.invocationCount()

                                + " times."

                ));
            }
        }


        return List.copyOf(findings);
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