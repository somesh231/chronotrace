package com.chronotrace.service.ai;

import com.chronotrace.dto.ai.AIInputEvidence;
import com.chronotrace.dto.ai.MethodRegression;
import com.chronotrace.dto.ai.RootCauseReport;

import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class EvidenceSanitizerService {

    private static final int MAX_METHODS = 10;

    private static final int MAX_IDENTIFIER_LENGTH = 250;

    private static final Pattern SAFE_IDENTIFIER =
            Pattern.compile("[a-zA-Z0-9_.$]+");

    private static final Set<String> ALLOWED_ENDPOINTS = Set.of(

            "/api/demo/fast",

            "/api/demo/slow",

            "/api/demo/orders",

            "/api/demo/error"

    );

    private static final Set<String> ALLOWED_METHOD_STATUSES =
            Set.of(

                    "ADDED",

                    "REMOVED",

                    "REGRESSED",

                    "IMPROVED",

                    "STABLE"

            );


    public AIInputEvidence sanitize(RootCauseReport report) {

        // Sort methods by absolute performance impact.

        List<MethodRegression> sortedMethods =
                report.methodRegressions()

                        .stream()

                        .sorted(

                                Comparator.comparingDouble(

                                        (MethodRegression method) ->

                                                Math.abs(

                                                        method.additionalExecutionTime()

                                                )

                                ).reversed()

                        )

                        .limit(MAX_METHODS)

                        .map(this::sanitizeMethod)

                        .toList();


        // Sanitize the primary regression candidate.

        MethodRegression primaryCandidate =

                report.primaryCandidate() == null

                        ? null

                        : sanitizeMethod(

                        report.primaryCandidate()

                );


        int omittedMethodCount = Math.max(

                report.methodRegressions().size()
                        - sortedMethods.size(),

                0

        );


        return new AIInputEvidence(

                sanitizeEndpoint(report.endpoint()),

                report.regressionStatus(),

                report.analysisStatus(),

                report.evidenceQuality(),

                report.baselineAverageLatency(),

                report.currentAverageLatency(),

                report.additionalRequestLatency(),

                report.regressionPercentage(),

                report.baselineEvidence().analysedSamples(),

                report.currentEvidence().analysedSamples(),

                report.baselineEvidence()
                        .evidenceCoveragePercentage(),

                report.currentEvidence()
                        .evidenceCoveragePercentage(),

                primaryCandidate,

                sortedMethods,

                omittedMethodCount

        );
    }


    private MethodRegression sanitizeMethod(

            MethodRegression method

    ) {

        return new MethodRegression(

                sanitizeIdentifier(method.className()),

                sanitizeIdentifier(method.methodName()),

                method.baselineAverageCallsPerRequest(),

                method.currentAverageCallsPerRequest(),

                method.baselineAverageExclusiveTime(),

                method.currentAverageExclusiveTime(),

                method.additionalExecutionTime(),

                method.percentageChange(),

                method.regressionContributionPercentage(),

                sanitizeStatus(method.status()),

                createObservation(method.status())

        );
    }


    private String sanitizeEndpoint(String endpoint) {

        if (endpoint == null) {

            return "[REDACTED_ENDPOINT]";
        }

        return ALLOWED_ENDPOINTS.contains(endpoint)

                ? endpoint

                : "[REDACTED_ENDPOINT]";
    }


    private String sanitizeIdentifier(String value) {

        if (value == null

                || value.length() > MAX_IDENTIFIER_LENGTH

                || !SAFE_IDENTIFIER.matcher(value).matches()) {

            return "[REDACTED_IDENTIFIER]";
        }

        return value;
    }


    private String sanitizeStatus(String status) {

        if (status == null) {

            return "UNKNOWN";
        }

        return ALLOWED_METHOD_STATUSES.contains(status)

                ? status

                : "UNKNOWN";
    }


    private String createObservation(String status) {

        return switch (sanitizeStatus(status)) {

            case "REGRESSED" ->

                    "Average exclusive execution time increased.";

            case "IMPROVED" ->

                    "Average exclusive execution time decreased.";

            case "ADDED" ->

                    "Method was captured only in the current benchmark.";

            case "REMOVED" ->

                    "Method was captured only in the baseline benchmark.";

            case "STABLE" ->

                    "Method execution time remained relatively stable.";

            default ->

                    "Method comparison status is unknown.";

        };
    }
}