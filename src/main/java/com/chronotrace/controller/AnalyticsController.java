package com.chronotrace.controller;

import com.chronotrace.dto.PerformanceSummary;
import com.chronotrace.dto.EndpointPerformance;
import com.chronotrace.dto.MethodBottleneck;
import com.chronotrace.dto.PerformanceTrend;

import com.chronotrace.service.AnalyticsService;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/summary")
    public PerformanceSummary getSummary(
            @RequestParam(
                    name = "hours",
                    defaultValue = "24"
            ) int hours
    ) {

        return analyticsService.getSummary(hours);
    }

    @GetMapping("/endpoints")
    public List<EndpointPerformance> getEndpoints(
            @RequestParam(
                    name = "hours",
                    defaultValue = "24"
            ) int hours
    ) {

        return analyticsService.getEndpoints(hours);
    }

    @GetMapping("/bottlenecks")
    public List<MethodBottleneck> getBottlenecks(
            @RequestParam(
                    name = "hours",
                    defaultValue = "24"
            ) int hours
    ) {

        return analyticsService.getBottlenecks(hours);
    }

    @GetMapping("/trend")
    public List<PerformanceTrend> getTrend(
            @RequestParam(
                    name = "hours",
                    defaultValue = "24"
            ) int hours
    ) {

        return analyticsService.getTrend(hours);
    }
}