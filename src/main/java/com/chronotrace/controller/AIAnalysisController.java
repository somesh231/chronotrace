package com.chronotrace.controller;

import com.chronotrace.dto.ai.AIPrompt;
import com.chronotrace.dto.ai.TraceEvidence;
import com.chronotrace.dto.ai.RootCauseReport;
import com.chronotrace.dto.ai.AIAnalysisResult;

import com.chronotrace.service.ai.EvidenceCollectionService;
import com.chronotrace.service.ai.RootCauseAnalysisService;
import com.chronotrace.service.ai.PromptBuilderService;
import com.chronotrace.service.ai.AIAnalysisService;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AIAnalysisController {

    private final EvidenceCollectionService evidenceCollectionService;

    private final RootCauseAnalysisService rootCauseAnalysisService;

    private final PromptBuilderService promptBuilderService;

    private final AIAnalysisService aiAnalysisService;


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

            @RequestParam("benchmarkId") String benchmarkId

    ) {

        return aiAnalysisService.generateAnalysis(

                baselineId,

                benchmarkId

        );
    }
}