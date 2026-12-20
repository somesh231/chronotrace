package com.chronotrace.service.ai;

import com.chronotrace.dto.ai.AIAnalysisResponse;
import com.chronotrace.dto.ai.AIRecommendation;
import com.chronotrace.dto.ai.RootCauseReport;

import com.chronotrace.exception.AIProviderException;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AIResponseValidator {

    private final ObjectMapper objectMapper;

    private static final Set<String> ALLOWED_LEVELS =

            Set.of("HIGH", "MEDIUM", "LOW");


    public AIAnalysisResponse validate(

            String generatedText,

            RootCauseReport report

    ) {

        if (generatedText == null

                || generatedText.isBlank()

                || generatedText.length() > 50_000) {

            throw invalidResponse();
        }


        AIAnalysisResponse response;

        try {

            response = objectMapper.readValue(

                    generatedText,

                    AIAnalysisResponse.class

            );

        } catch (RuntimeException exception) {

            throw invalidResponse();
        }


        if (response == null

                || isBlank(response.summary())

                || response.confidence() == null

                || !ALLOWED_LEVELS.contains(response.confidence())) {

            throw invalidResponse();
        }


        validateList(response.observedFacts());

        validateList(response.potentialCauses());

        validateList(response.limitations());

        validateList(response.verificationSteps());


        if (response.recommendations() == null

                || response.recommendations().size() > 20) {

            throw invalidResponse();
        }


        for (AIRecommendation recommendation

                : response.recommendations()) {

            if (recommendation == null

                    || recommendation.priority() == null

                    || !ALLOWED_LEVELS.contains(

                    recommendation.priority()

            )

                    || isBlank(recommendation.title())

                    || isBlank(recommendation.description())

                    || isBlank(recommendation.supportingEvidence())

                    || isBlank(recommendation.verificationStep())

                    || isBlank(recommendation.expectedBenefit())) {

                throw invalidResponse();
            }
        }


        // Prevent unsupported primary regression candidates.

        String expectedSuspect = null;


        if (report.primaryCandidate() != null) {

            expectedSuspect =

                    report.primaryCandidate().className()

                            + "."

                            + report.primaryCandidate().methodName();
        }


        String generatedSuspect = response.primarySuspect();


        if (generatedSuspect != null

                && !generatedSuspect.equals(expectedSuspect)) {

            throw new AIProviderException(

                    "UNSUPPORTED_AI_SUSPECT",

                    "The AI identified an unsupported primary suspect."

            );
        }


        // Confidence cannot exceed the available evidence quality.

        String confidence = limitConfidence(

                response.confidence(),

                report.evidenceQuality()

        );


        return new AIAnalysisResponse(

                response.summary(),

                generatedSuspect,

                confidence,

                response.observedFacts(),

                response.potentialCauses(),

                response.recommendations(),

                response.limitations(),

                response.verificationSteps()

        );
    }


    private String limitConfidence(

            String confidence,

            String evidenceQuality

    ) {

        if ("LOW".equals(evidenceQuality)) {

            return "LOW";
        }


        if ("MEDIUM".equals(evidenceQuality)

                && "HIGH".equals(confidence)) {

            return "MEDIUM";
        }


        return confidence;
    }


    private void validateList(List<String> values) {

        if (values == null || values.size() > 30) {

            throw invalidResponse();
        }


        for (String value : values) {

            if (isBlank(value) || value.length() > 4000) {

                throw invalidResponse();
            }
        }
    }


    private boolean isBlank(String value) {

        return value == null || value.isBlank();
    }


    private AIProviderException invalidResponse() {

        return new AIProviderException(

                "INVALID_AI_RESPONSE",

                "Gemini returned an invalid analysis structure."

        );
    }
}