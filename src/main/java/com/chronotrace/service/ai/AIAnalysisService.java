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
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AIAnalysisService {

    private final RootCauseAnalysisService rootCauseAnalysisService;

    private final PromptBuilderService promptBuilderService;

    private final GeminiClient geminiClient;

    private final AIResponseValidator aiResponseValidator;

    private final GeminiConfig geminiConfig;

    private final AICacheKeyGenerator cacheKeyGenerator;

    private final AIAnalysisHistoryService historyService;


    // Preserve compatibility with existing callers.

    public AIAnalysisResult generateAnalysis(

            String baselineId,

            String benchmarkId

    ) {

        return generateAnalysis(

                baselineId,

                benchmarkId,

                false

        );
    }


    // Synchronization prevents duplicate generation
    // within a single running application instance.

    public synchronized AIAnalysisResult generateAnalysis(

            String baselineId,

            String benchmarkId,

            boolean forceRefresh

    ) {

        long startTime = System.nanoTime();


        // Step 1: Collect current deterministic evidence.

        RootCauseReport report =

                rootCauseAnalysisService.analyseRegression(

                        baselineId,

                        benchmarkId

                );


        // Step 2: Build the prompt.

        AIPrompt prompt =

                promptBuilderService.buildPrompt(report);


        // Step 3: Generate the cache key.

        String cacheKey =

                cacheKeyGenerator.generateKey(

                        baselineId,

                        benchmarkId,

                        prompt

                );


        // Step 4: Check persistent cache.

        if (!forceRefresh) {

            Optional<AIAnalysisResult> cachedResult =

                    historyService.findCachedAnalysis(cacheKey);


            if (cachedResult.isPresent()) {

                long elapsedTime =

                        (System.nanoTime() - startTime)

                                / 1_000_000;


                log.info(

                        "AI cache HIT. Analysis ID: {}, "
                                + "processing time: {} ms",

                        cachedResult.get().analysisId(),

                        elapsedTime

                );


                return cachedResult.get();
            }
        }


        log.info(

                "AI cache {}. Benchmark ID: {}",

                forceRefresh ? "BYPASSED" : "MISS",

                benchmarkId

        );


        // Step 5: Generate a new AI report.

        AIAnalysisResult result =

                executeAIAnalysis(report, prompt);


        // Step 6: Persist the report.

        return historyService.saveAnalysis(

                baselineId,

                benchmarkId,

                cacheKey,

                result

        );
    }


    private AIAnalysisResult executeAIAnalysis(

            RootCauseReport report,

            AIPrompt prompt

    ) {

        GeminiResult geminiResult = null;

        try {

            geminiResult =

                    geminiClient.generateAnalysis(prompt);


            AIAnalysisResponse analysis =

                    aiResponseValidator.validate(

                            geminiResult.generatedText(),

                            report

                    );


            return new AIAnalysisResult(

                    report.analysisId(),

                    "LLM",

                    "GOOGLE_GEMINI",

                    geminiResult.model(),

                    "COMPLETED",

                    prompt.promptVersion(),

                    geminiResult.inputTokens(),

                    geminiResult.outputTokens(),

                    geminiResult.totalTokens(),

                    geminiResult.responseTime(),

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

                    exception.getErrorCode(),

                    geminiResult

            );
        }
    }


    private AIAnalysisResult generateFallback(

            RootCauseReport report,

            AIPrompt prompt,

            String reason,

            GeminiResult attemptedResult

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

                attemptedResult == null

                        ? null

                        : attemptedResult.inputTokens(),

                attemptedResult == null

                        ? null

                        : attemptedResult.outputTokens(),

                attemptedResult == null

                        ? null

                        : attemptedResult.totalTokens(),

                attemptedResult == null

                        ? null

                        : attemptedResult.responseTime(),

                reason,

                report,

                fallbackAnalysis,

                Instant.now()

        );
    }
}