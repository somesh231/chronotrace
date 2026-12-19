package com.chronotrace.aspect;

import com.chronotrace.dto.SpanContext;
import com.chronotrace.entity.MethodTrace;
import com.chronotrace.service.AsyncTraceService;
import com.chronotrace.util.TraceContext;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

@Aspect
@Component
@RequiredArgsConstructor
@Slf4j
public class MethodTraceAspect {

    private final AsyncTraceService asyncTraceService;

    @Around(
            "execution(* com.chronotrace.service.OrderService.*(..))"
                    + " || execution(* com.chronotrace.service.OrderDataService.*(..))"
                    + " || execution(* com.chronotrace.controller.DemoController.*(..))"
    )
    public Object monitorMethod(
            ProceedingJoinPoint joinPoint
    ) throws Throwable {

        String traceId = TraceContext.getTraceId();

        if (traceId == null) {

            return joinPoint.proceed();
        }

        String className = joinPoint.getSignature()
                .getDeclaringTypeName();

        String methodName = joinPoint.getSignature()
                .getName();

        SpanContext span = TraceContext.startSpan();

        Instant startTime = Instant.now();

        long startNanoTime = System.nanoTime();

        boolean failed = false;

        String errorMessage = null;

        try {

            return joinPoint.proceed();

        } catch (Throwable exception) {

            failed = true;

            errorMessage = exception.getClass()
                    .getSimpleName();

            throw exception;

        } finally {

            try {

                long executionTime =
                        TimeUnit.NANOSECONDS.toMillis(
                                System.nanoTime()
                                        - startNanoTime
                        );

                MethodTrace trace = MethodTrace.builder()
                        .traceId(traceId)
                        .spanId(span.spanId())
                        .parentSpanId(span.parentSpanId())
                        .depth(span.depth())
                        .className(className)
                        .methodName(methodName)
                        .executionTime(executionTime)
                        .startTime(startTime)
                        .endTime(Instant.now())
                        .failed(failed)
                        .errorMessage(errorMessage)
                        .build();

                asyncTraceService.submitMethodTrace(trace);

            } catch (Exception exception) {

                log.warn(
                        "Unable to submit method trace: {}",
                        methodName,
                        exception
                );

            } finally {

                TraceContext.endSpan();
            }
        }
    }
}