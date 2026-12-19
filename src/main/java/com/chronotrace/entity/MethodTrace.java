package com.chronotrace.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(
        name = "method_traces",
        indexes = {
                @Index(
                        name = "idx_method_trace_id",
                        columnList = "trace_id"
                ),
                @Index(
                        name = "idx_method_span_id",
                        columnList = "span_id"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MethodTrace {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "trace_id", nullable = false)
    private String traceId;

    @Column(name = "span_id", unique = true)
    private String spanId;

    @Column(name = "parent_span_id")
    private String parentSpanId;

    private Integer depth;

    private String className;

    private String methodName;

    private long executionTime;

    private Instant startTime;

    private Instant endTime;

    private boolean failed;

    private String errorMessage;
}