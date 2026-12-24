package com.chronotrace.controller;

import com.chronotrace.dto.ai.AIPrompt;
import com.chronotrace.dto.ai.TraceEvidence;
import com.chronotrace.dto.ai.RootCauseReport;
import com.chronotrace.dto.ai.AIAnalysisResult;
import com.chronotrace.dto.ai.AIAnalysisHistoryResponse;
import com.chronotrace.dto.ai.AIUsageStats;

import com.chronotrace.service.ai.EvidenceCollectionService;
import com.chronotrace.service.ai.RootCauseAnalysisService;
import com.chronotrace.service.ai.PromptBuilderService;
import com.chronotrace.service.ai.AIAnalysisService;
import com.chronotrace.service.ai.AIAnalysisHistoryService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AIAnalysisController {

    private final EvidenceCollectionService evidenceCollectionService;

    private final RootCauseAnalysisService rootCauseAnalysisService;

    private final PromptBuilderService promptBuilderService;

    private final AIAnalysisService aiAnalysisService;

    private final AIAnalysisHistoryService historyService;


    @GetMapping("/evidence/{traceId}")
    public TraceEvidence getTraceEvidence(

            @PathVariable("traceId") String traceId

    ) {

        return evidenceCollectionService.collectEvidence(traceId);
    }


    @GetMapping("/root-cause")
    public RootCauseReport analyseRootCause(

            @RequestParam("baselineId") String baselineId,

            @RequestParam("benchmarkId") String benchmarkId

    ) {

        return rootCauseAnalysisService.analyseRegression(

                baselineId,

                benchmarkId

        );
    }


    @GetMapping("/prompt-preview")
    public AIPrompt previewPrompt(

            @RequestParam("baselineId") String baselineId,

            @RequestParam("benchmarkId") String benchmarkId

    ) {

        RootCauseReport report =

                rootCauseAnalysisService.analyseRegression(

                        baselineId,

                        benchmarkId

                );

        return promptBuilderService.buildPrompt(report);
    }


    @PostMapping("/analyse")
    public AIAnalysisResult generateAIAnalysis(

            @RequestParam("baselineId") String baselineId,

            @RequestParam("benchmarkId") String benchmarkId,

            @RequestParam(
                    name = "forceRefresh",
                    defaultValue = "false"
            )
            boolean forceRefresh

    ) {

        return aiAnalysisService.generateAnalysis(

                baselineId,

                benchmarkId,

                forceRefresh

        );
    }


    @GetMapping("/history")
    public List<AIAnalysisHistoryResponse> getHistory() {

        return historyService.getHistory();
    }


    @GetMapping("/history/{analysisId}")
    public AIAnalysisResult getAnalysis(

            @PathVariable("analysisId") String analysisId

    ) {

        return historyService.getAnalysis(analysisId);
    }


    @GetMapping("/history/benchmark/{benchmarkId}")
    public List<AIAnalysisHistoryResponse> getBenchmarkHistory(

            @PathVariable("benchmarkId") String benchmarkId

    ) {

        return historyService.getHistoryByBenchmark(

                benchmarkId

        );
    }


    @GetMapping("/usage")
    public AIUsageStats getUsageStats() {

        return historyService.getUsageStats();
    }


    @DeleteMapping("/cache/{analysisId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void invalidateCache(

            @PathVariable("analysisId") String analysisId

    ) {

        historyService.invalidateCache(analysisId);
    }
}