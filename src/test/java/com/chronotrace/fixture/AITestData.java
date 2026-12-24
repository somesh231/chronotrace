package com.chronotrace.fixture;

import com.chronotrace.dto.ai.*;

import java.time.Instant;
import java.util.List;

public final class AITestData {

    public static final String BASELINE_ID =
            "baseline-test-001";

    public static final String BENCHMARK_ID =
            "benchmark-test-002";

    public static final String ANALYSIS_ID =
            "analysis-test-001";

    public static final String ENDPOINT =
            "/api/demo/orders";

    public static final String CLASS_NAME =
            "com.chronotrace.service.OrderDataService";

    public static final String METHOD_NAME =
            "fetchOrders";

    public static final String PRIMARY_SUSPECT =
            CLASS_NAME + "." + METHOD_NAME;

    private AITestData() {
    }

    public static MethodRegression createMethodRegression() {

        return new MethodRegression(
                CLASS_NAME,
                METHOD_NAME,
                1.0,
                1.0,
                203.0,
                703.5,
                500.5,
                246.55,
                99.49,
                "REGRESSED",
                "Method exclusive execution time increased."
        );
    }

    public static BenchmarkEvidence createBaselineEvidence() {

        MethodEvidence method = new MethodEvidence(
                CLASS_NAME,
                METHOD_NAME,
                20,
                4060L,
                4060L,
                203.0,
                203.0,
                210L,
                0,
                43.37
        );

        return new BenchmarkEvidence(
                "baseline-benchmark-test-001",
                ENDPOINT,
                20,
                20,
                20,
                0,
                100.0,
                468.1,
                468.1,
                List.of(method),
                List.of()
        );
    }

    public static BenchmarkEvidence createCurrentEvidence() {

        MethodEvidence method = new MethodEvidence(
                CLASS_NAME,
                METHOD_NAME,
                20,
                14070L,
                14070L,
                703.5,
                703.5,
                710L,
                0,
                72.44
        );

        return new BenchmarkEvidence(
                BENCHMARK_ID,
                ENDPOINT,
                20,
                20,
                20,
                0,
                100.0,
                971.15,
                971.15,
                List.of(method),
                List.of()
        );
    }

    public static RootCauseReport createRootCauseReport() {

        MethodRegression candidate =
                createMethodRegression();

        return new RootCauseReport(
                ANALYSIS_ID,
                BASELINE_ID,
                "Orders API Test Baseline",
                ENDPOINT,
                "FAILED",
                "CANDIDATE_IDENTIFIED",
                "HIGH",
                468.1,
                971.15,
                503.05,
                107.47,
                candidate,
                List.of(candidate),
                createBaselineEvidence(),
                createCurrentEvidence(),
                List.of(
                        "Average request latency increased.",
                        "fetchOrders has the largest measured regression."
                ),
                List.of(
                        "Inspect the fetchOrders implementation.",
                        "Profile method execution.",
                        "Repeat the benchmark after optimization."
                ),
                Instant.parse("2026-12-20T10:00:00Z")
        );
    }

    public static AIAnalysisResponse createAIResponse() {

        AIRecommendation recommendation =
                new AIRecommendation(
                        "HIGH",
                        "Investigate fetchOrders",
                        "Inspect operations responsible for increased latency.",
                        "Exclusive execution time increased by 500.5 ms.",
                        "Profile the method and repeat the benchmark.",
                        "Potential reduction in request latency."
                );

        return new AIAnalysisResponse(
                "The Orders API has experienced a performance regression.",
                PRIMARY_SUSPECT,
                "HIGH",
                List.of(
                        "Average latency increased from 468.1 to 971.15 ms.",
                        "Method invocation count remained unchanged."
                ),
                List.of(
                        "An operation inside fetchOrders may have become slower."
                ),
                List.of(recommendation),
                List.of(
                        "Method timings do not prove the underlying cause."
                ),
                List.of(
                        "Inspect source code.",
                        "Profile the method.",
                        "Run another benchmark."
                )
        );
    }

    public static GeminiResult createGeminiResult(
            String generatedText
    ) {

        return new GeminiResult(
                "gemini-3.5-flash-lite",
                generatedText,
                1647,
                623,
                2270,
                4569L
        );
    }

    public static AIAnalysisResult createAIAnalysisResult() {

        return new AIAnalysisResult(
                ANALYSIS_ID,
                "LLM",
                "GOOGLE_GEMINI",
                "gemini-3.5-flash-lite",
                "COMPLETED",
                "1.0.0",
                1647,
                623,
                2270,
                4569L,
                null,
                createRootCauseReport(),
                createAIResponse(),
                Instant.parse("2026-12-20T10:00:05Z")
        );
    }
}