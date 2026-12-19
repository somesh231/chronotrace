package com.chronotrace.util;

import com.chronotrace.dto.SpanContext;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;

public final class TraceContext {

    private static final ThreadLocal<String> TRACE_ID =
            new ThreadLocal<>();

    private static final ThreadLocal<Deque<String>> SPAN_STACK =
            ThreadLocal.withInitial(ArrayDeque::new);

    private TraceContext() {
    }

    public static void setTraceId(String traceId) {

        SPAN_STACK.remove();

        TRACE_ID.set(traceId);
    }

    public static String getTraceId() {

        return TRACE_ID.get();
    }

    public static SpanContext startSpan() {

        Deque<String> stack = SPAN_STACK.get();

        String parentSpanId = stack.peek();

        String spanId = UUID.randomUUID().toString();

        int depth = stack.size();

        stack.push(spanId);

        return new SpanContext(
                spanId,
                parentSpanId,
                depth
        );
    }

    public static void endSpan() {

        Deque<String> stack = SPAN_STACK.get();

        if (!stack.isEmpty()) {

            stack.pop();
        }
    }

    public static void clear() {

        TRACE_ID.remove();

        SPAN_STACK.remove();
    }
}