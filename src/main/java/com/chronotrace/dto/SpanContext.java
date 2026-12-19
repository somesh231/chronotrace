package com.chronotrace.dto;

public record SpanContext(
        String spanId,
        String parentSpanId,
        int depth
) {
}