package com.chronotrace.dto.ai;

public record AIRecommendation(

        String priority,

        String title,

        String description,

        String supportingEvidence,

        String verificationStep,

        String expectedBenefit

) {
}