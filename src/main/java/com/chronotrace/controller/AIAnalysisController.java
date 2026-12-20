package com.chronotrace.controller;

import com.chronotrace.dto.ai.TraceEvidence;

import com.chronotrace.service.ai.EvidenceCollectionService;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AIAnalysisController {

    private final EvidenceCollectionService evidenceCollectionService;


    @GetMapping("/evidence/{traceId}")
    public TraceEvidence getTraceEvidence(

            @PathVariable("traceId") String traceId

    ) {

        return evidenceCollectionService.collectEvidence(traceId);
    }
}