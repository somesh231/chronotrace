package com.chronotrace.controller;

import com.chronotrace.dto.BaselineResponse;
import com.chronotrace.dto.CreateBaselineRequest;
import com.chronotrace.dto.RegressionReport;
import com.chronotrace.service.BenchmarkRegressionService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/benchmarks/baselines")
@RequiredArgsConstructor
public class BenchmarkBaselineController {

    private final BenchmarkRegressionService regressionService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BaselineResponse createBaseline(

            @RequestBody CreateBaselineRequest request

    ) {

        return regressionService.createBaseline(request);
    }

    @GetMapping
    public List<BaselineResponse> getBaselines() {

        return regressionService.getBaselines();
    }

    @GetMapping("/{baselineId}")
    public BaselineResponse getBaseline(

            @PathVariable("baselineId") String baselineId

    ) {

        return regressionService.getBaseline(baselineId);
    }

    @GetMapping("/{baselineId}/compare")
    public RegressionReport compare(

            @PathVariable("baselineId")
            String baselineId,

            @RequestParam("benchmarkId")
            String benchmarkId

    ) {

        return regressionService.compare(
                baselineId,
                benchmarkId
        );
    }

    @DeleteMapping("/{baselineId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBaseline(

            @PathVariable("baselineId") String baselineId

    ) {

        regressionService.deleteBaseline(baselineId);
    }
}