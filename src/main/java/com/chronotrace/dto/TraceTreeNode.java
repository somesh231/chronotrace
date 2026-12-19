package com.chronotrace.dto;

import lombok.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TraceTreeNode {

    private String traceId;

    private String spanId;

    private String parentSpanId;

    private Integer depth;

    private String className;

    private String methodName;

    private long executionTime;

    private Instant startTime;

    private Instant endTime;

    private boolean failed;

    private String errorMessage;

    @Builder.Default
    private List<TraceTreeNode> children =
            new ArrayList<>();
}