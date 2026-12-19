package com.chronotrace.dto;

import com.chronotrace.entity.RequestTrace;
import com.chronotrace.entity.MethodTrace;

public sealed interface TraceEvent {

    record RequestEvent(
            RequestTrace trace
    ) implements TraceEvent {
    }

    record MethodEvent(
            MethodTrace trace
    ) implements TraceEvent {
    }
}