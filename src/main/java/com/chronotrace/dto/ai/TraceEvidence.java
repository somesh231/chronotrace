package com.chronotrace.dto.ai;

import java.time.Instant;
import java.util.List;

public record TraceEvidence(

        String traceId,

        String requestMethod,

        String requestUri,

        int responseStatus,

        long totalExecutionTime,

        boolean slowRequest,

        boolean failed,

        String errorMessage,

        Instant timestamp,

        int totalSpans,

        int uniqueMethods,

        int maximumDepth,

        int failedSpans,

        long attributedExecutionTime,

        long unattributedExecutionTime,

        double traceCoveragePercentage,

        MethodEvidence topBottleneck,

        List<MethodEvidence> methods,

        List<EvidenceFinding> findings

) {
}