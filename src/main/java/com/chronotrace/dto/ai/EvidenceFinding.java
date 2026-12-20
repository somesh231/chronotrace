package com.chronotrace.dto.ai;

public record EvidenceFinding(

        String type,

        String severity,

        String message,

        String supportingEvidence

) {
}