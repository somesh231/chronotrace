package com.chronotrace.controller;

import com.chronotrace.dto.BenchmarkRequest;
import com.chronotrace.dto.BenchmarkResponse;

import com.chronotrace.service.BenchmarkService;
import com.chronotrace.service.BenchmarkHistoryService;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/benchmarks")
@RequiredArgsConstructor
public class BenchmarkController {

    private final BenchmarkService benchmarkService;

    private final BenchmarkHistoryService historyService;

    @PostMapping("/run")
    public BenchmarkResponse runBenchmark(
            @RequestBody BenchmarkRequest request
    ) {

        BenchmarkResponse response =
                benchmarkService.runBenchmark(request);

        return historyService.saveBenchmark(response);
    }

    @GetMapping("/history")
    public List<BenchmarkResponse> getHistory() {

        return historyService.getHistory();
    }

    @GetMapping("/history/endpoint")
    public List<BenchmarkResponse> getHistoryByEndpoint(

            @RequestParam("endpoint") String endpoint

    ) {

        return historyService.getHistoryByEndpoint(
                endpoint
        );
    }

    @GetMapping("/history/{benchmarkId}")
    public BenchmarkResponse getBenchmark(

            @PathVariable("benchmarkId") String benchmarkId

    ) {

        return historyService.getBenchmark(benchmarkId);
    }
}