package com.chronotrace.service.ai;

import com.chronotrace.config.GeminiConfig;

import com.chronotrace.dto.ai.AIAnalysisResponse;
import com.chronotrace.dto.ai.AIAnalysisResult;
import com.chronotrace.dto.ai.AIPrompt;
import com.chronotrace.dto.ai.AIRecommendation;
import com.chronotrace.dto.ai.GeminiResult;
import com.chronotrace.dto.ai.RootCauseReport;

import com.chronotrace.exception.AIProviderException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AIAnalysisService {

    private final RootCauseAnalysisService rootCauseAnalysisService;

    private final PromptBuilderService promptBuilderService;

    private final GeminiClient geminiClient;

    private final AIResponseValidator aiResponseValidator;

    private final GeminiConfig geminiConfig;


    public AIAnalysisResult generateAnalysis(

            String baselineId,

            String benchmarkId

    ) {

        // Step 1: Generate deterministic evidence.

        RootCauseReport report =

                rootCauseAnalysisService.analyseRegression(

                        baselineId,

                        benchmarkId

                );


        // Step 2: Generate the sanitized AI prompt.

        AIPrompt prompt =

                promptBuilderService.buildPrompt(report);


        // Step 3: Call Gemini and validate its response.

        try {

            GeminiResult result =

                    geminiClient.generateAnalysis(prompt);


            AIAnalysisResponse analysis =

                    aiResponseValidator.validate(

                            result.generatedText(),

                            report

                    );


            return new AIAnalysisResult(

                    report.analysisId(),

                    "LLM",

                    "GOOGLE_GEMINI",

                    result.model(),

                    "COMPLETED",

                    prompt.promptVersion(),

                    result.inputTokens(),

                    result.outputTokens(),

                    result.totalTokens(),

                    result.responseTime(),

                    null,

                    report,

                    analysis,

                    Instant.now()

            );


        } catch (AIProviderException exception) {

            log.warn(

                    "AI analysis fallback. Error code: {}",

                    exception.getErrorCode()

            );


            return generateFallback(

                    report,

                    prompt,

                    exception.getErrorCode()

            );
        }
    }


    private AIAnalysisResult generateFallback(

            RootCauseReport report,

            AIPrompt prompt,

            String reason

    ) {

        String primarySuspect = null;


        if (report.primaryCandidate() != null) {

            primarySuspect =

                    report.primaryCandidate().className()

                            + "."

                            + report.primaryCandidate().methodName();
        }


        List<AIRecommendation> recommendations =

                report.recommendations()

                        .stream()

                        .map(recommendation ->

                                new AIRecommendation(

                                        "MEDIUM",

                                        "Recommended investigation",

                                        recommendation,

                                        "Based on deterministic benchmark evidence.",

                                        "Validate using profiling and repeated benchmarks.",

                                        "Potential improvement in performance understanding."

                                )

                        )

                        .toList();


        AIAnalysisResponse fallbackAnalysis =

                new AIAnalysisResponse(

                        "External AI analysis is unavailable. "

                                + "Showing deterministic ChronoTrace analysis. "

                                + "Analysis status: "

                                + report.analysisStatus(),

                        primarySuspect,

                        "LOW",

                        report.findings(),

                        List.of(),

                        recommendations,

                        List.of(

                                "This response was generated using Java rules.",

                                "No validated LLM-generated explanation is available.",

                                "Method-level timing does not prove the underlying root cause."

                        ),

                        List.of(

                                "Inspect the relevant source code.",

                                "Use a Java profiler to investigate execution behaviour.",

                                "Repeat the benchmark after verified changes."

                        )

                );


        return new AIAnalysisResult(

                report.analysisId(),

                "RULE_BASED",

                "CHRONOTRACE",

                geminiConfig.getModel(),

                "FALLBACK",

                prompt.promptVersion(),

                null,

                null,

                null,

                null,

                reason,

                report,

                fallbackAnalysis,

                Instant.now()

        );
    }
}