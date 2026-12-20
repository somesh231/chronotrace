package com.chronotrace.controller;

import com.chronotrace.entity.ReplayHistory;
import com.chronotrace.service.ReplayService;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/replay")
@RequiredArgsConstructor
public class ReplayController {

    private final ReplayService replayService;

    @PostMapping("/{traceId}")
    public ReplayHistory replayRequest(
            @PathVariable String traceId
    ) {

        return replayService.replayRequest(traceId);
    }

    @GetMapping("/history")
    public List<ReplayHistory> getReplayHistory() {

        return replayService.getReplayHistory();
    }

    @GetMapping("/history/trace/{traceId}")
    public List<ReplayHistory> getHistoryByTraceId(
            @PathVariable String traceId
    ) {

        return replayService.getHistoryByTraceId(
                traceId
        );
    }

    @GetMapping("/history/{id}")
    public ReplayHistory getReplayById(
            @PathVariable Long id
    ) {

        return replayService.getReplayById(id);
    }
}