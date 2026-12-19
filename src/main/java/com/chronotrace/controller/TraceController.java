package com.chronotrace.controller;

import com.chronotrace.dto.TraceTreeNode;

import com.chronotrace.entity.MethodTrace;
import com.chronotrace.entity.RequestTrace;

import com.chronotrace.service.AsyncTraceService;
import com.chronotrace.service.MethodTraceService;
import com.chronotrace.service.RequestTraceService;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/traces")
@RequiredArgsConstructor
public class TraceController {

    private final RequestTraceService traceService;

    private final MethodTraceService methodTraceService;

    private final AsyncTraceService asyncTraceService;

    @GetMapping
    public List<RequestTrace> getAllTraces() {

        return traceService.getAllTraces();
    }

    @GetMapping("/{traceId}/methods")
    public List<MethodTrace> getMethodTraces(
            @PathVariable("traceId") String traceId
    ) {

        return methodTraceService
                .getMethodTraces(traceId);
    }

    @GetMapping("/{traceId}/tree")
    public List<TraceTreeNode> getTraceTree(
            @PathVariable("traceId") String traceId
    ) {

        return methodTraceService
                .getTraceTree(traceId);
    }

    @GetMapping("/queue/stats")
    public Map<String, Object> getQueueStats() {

        return asyncTraceService.getQueueStats();
    }
}