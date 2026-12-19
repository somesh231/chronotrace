package com.chronotrace.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "request_traces")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RequestTrace {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String traceId;

    private String requestMethod;

    private String requestUri;

    private int responseStatus;

    private long executionTime;

    private Instant timestamp;

    private boolean slowRequest;

    private boolean failed;

    private String errorMessage;
}