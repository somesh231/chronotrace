package com.chronotrace.service;

import com.chronotrace.dto.PerformanceSummary;
import com.chronotrace.dto.EndpointPerformance;
import com.chronotrace.dto.MethodBottleneck;
import com.chronotrace.dto.PerformanceTrend;

import com.chronotrace.repository.AnalyticsRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AnalyticsService {

    private final AnalyticsRepository analyticsRepository;

    public PerformanceSummary getSummary(int hours) {

        return analyticsRepository
                .getPerformanceSummary(getSince(hours));
    }

    public List<EndpointPerformance> getEndpoints(int hours) {

        return analyticsRepository
                .getEndpointPerformance(getSince(hours));
    }

    public List<MethodBottleneck> getBottlenecks(int hours) {

        return analyticsRepository
                .getMethodBottlenecks(getSince(hours));
    }

    public List<PerformanceTrend> getTrend(int hours) {

        return analyticsRepository
                .getPerformanceTrend(getSince(hours));
    }

    private Instant getSince(int hours) {

        if (hours < 1 || hours > 168) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Hours must be between 1 and 168"
            );
        }

        return Instant.now()
                .minus(hours, ChronoUnit.HOURS);
    }
}