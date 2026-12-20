package com.chronotrace.controller;

import com.chronotrace.dto.ai.TraceEvidence;
import com.chronotrace.dto.ai.RootCauseReport;

import com.chronotrace.service.ai.EvidenceCollectionService;
import com.chronotrace.service.ai.RootCauseAnalysisService;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AIAnalysisController {

    private final EvidenceCollectionService evidenceCollectionService;

    private final RootCauseAnalysisService rootCauseAnalysisService;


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
}