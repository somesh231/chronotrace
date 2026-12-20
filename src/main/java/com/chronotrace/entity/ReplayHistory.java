package com.chronotrace.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(
        name = "replay_history",
        indexes = {
                @Index(
                        name = "idx_replay_original_trace",
                        columnList = "original_trace_id"
                )
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReplayHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "original_trace_id",
            nullable = false
    )
    private String originalTraceId;

    private String replayTraceId;

    private String requestMethod;

    private String requestUri;

    private Integer originalStatus;

    private Integer replayStatus;

    private Long originalExecutionTime;

    private Long replayExecutionTime;

    private Long clientExecutionTime;

    private Long timeDifference;

    private Double improvementPercentage;

    private String result;

    private String errorMessage;

    private Instant replayedAt;
}