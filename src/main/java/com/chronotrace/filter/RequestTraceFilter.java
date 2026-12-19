package com.chronotrace.filter;

import com.chronotrace.entity.RequestTrace;
import com.chronotrace.service.AsyncTraceService;
import com.chronotrace.util.TraceContext;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
@Slf4j
public class RequestTraceFilter
        extends OncePerRequestFilter {

    private final AsyncTraceService asyncTraceService;

    private static final long SLOW_REQUEST_THRESHOLD = 500;

    @Override
    protected boolean shouldNotFilter(
            HttpServletRequest request) {

        return !request.getRequestURI()
                .startsWith("/api/demo/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String traceId = UUID.randomUUID().toString();

        long startTime = System.nanoTime();

        Instant timestamp = Instant.now();

        String errorMessage = null;

        boolean exceptionOccurred = false;

        TraceContext.setTraceId(traceId);

        try {

            response.setHeader(
                    "X-Trace-Id",
                    traceId
            );

            filterChain.doFilter(request, response);

        } catch (IOException | ServletException |
                 RuntimeException exception) {

            exceptionOccurred = true;

            errorMessage = exception.getClass()
                    .getSimpleName();

            throw exception;

        } finally {

            try {

                long executionTime =
                        TimeUnit.NANOSECONDS.toMillis(
                                System.nanoTime() - startTime
                        );

                int status = response.getStatus();

                if (exceptionOccurred && status < 400) {

                    status = 500;
                }

                RequestTrace trace = RequestTrace.builder()
                        .traceId(traceId)
                        .requestMethod(request.getMethod())
                        .requestUri(request.getRequestURI())
                        .responseStatus(status)
                        .executionTime(executionTime)
                        .timestamp(timestamp)
                        .slowRequest(
                                executionTime > SLOW_REQUEST_THRESHOLD
                        )
                        .failed(status >= 400)
                        .errorMessage(errorMessage)
                        .build();

                asyncTraceService.submitRequestTrace(trace);

            } catch (Exception exception) {

                log.warn(
                        "Unable to submit request trace: {}",
                        traceId,
                        exception
                );

            } finally {

                TraceContext.clear();
            }
        }
    }
}