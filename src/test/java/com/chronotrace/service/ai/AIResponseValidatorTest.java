package com.chronotrace.service.ai;

import com.chronotrace.dto.ai.AIAnalysisResponse;
import com.chronotrace.dto.ai.AIRecommendation;
import com.chronotrace.dto.ai.RootCauseReport;
import com.chronotrace.exception.AIProviderException;
import com.chronotrace.fixture.AITestData;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AIResponseValidatorTest {

    private ObjectMapper objectMapper;

    private AIResponseValidator validator;

    private RootCauseReport report;

    @BeforeEach
    void setUp() {

        objectMapper = new ObjectMapper();

        validator = new AIResponseValidator(objectMapper);

        report = AITestData.createRootCauseReport();
    }

    // Test 1: Valid response

    @Test
    void shouldAcceptValidAIResponse() {

        AIAnalysisResponse expected =
                AITestData.createAIResponse();

        String json =
                objectMapper.writeValueAsString(expected);

        AIAnalysisResponse actual =
                validator.validate(json, report);

        assertNotNull(actual);

        assertEquals(
                expected.summary(),
                actual.summary()
        );

        assertEquals(
                AITestData.PRIMARY_SUSPECT,
                actual.primarySuspect()
        );

        assertEquals("HIGH", actual.confidence());

        assertEquals(
                expected.recommendations(),
                actual.recommendations()
        );
    }

    // Test 2: Null response

    @Test
    void shouldRejectNullResponse() {

        assertThrows(
                AIProviderException.class,
                () -> validator.validate(null, report)
        );
    }

    // Test 3: Empty response

    @Test
    void shouldRejectEmptyResponse() {

        assertThrows(
                AIProviderException.class,
                () -> validator.validate("", report)
        );
    }

    // Test 4: Invalid JSON

    @Test
    void shouldRejectInvalidJson() {

        String invalidJson = "{invalid-json";

        assertThrows(
                AIProviderException.class,
                () -> validator.validate(
                        invalidJson,
                        report
                )
        );
    }

    // Test 5: Oversized response

    @Test
    void shouldRejectOversizedResponse() {

        String oversizedResponse =
                "a".repeat(50001);

        assertThrows(
                AIProviderException.class,
                () -> validator.validate(
                        oversizedResponse,
                        report
                )
        );
    }

    // Test 6: Missing summary

    @Test
    void shouldRejectMissingSummary() {

        ObjectNode response = createResponseNode();

        response.remove("summary");

        assertRejected(response);
    }

    // Test 7: Blank summary

    @Test
    void shouldRejectBlankSummary() {

        ObjectNode response = createResponseNode();

        response.put("summary", "   ");

        assertRejected(response);
    }

    // Test 8: Invalid confidence

    @Test
    void shouldRejectInvalidConfidence() {

        ObjectNode response = createResponseNode();

        response.put("confidence", "EXTREME");

        assertRejected(response);
    }

    // Test 9: Fabricated method

    @Test
    void shouldRejectUnsupportedPrimarySuspect() {

        ObjectNode response = createResponseNode();

        response.put(
                "primarySuspect",
                "com.chronotrace.service.UnknownService.fakeMethod"
        );

        AIProviderException exception = assertThrows(
                AIProviderException.class,
                () -> validator.validate(
                        response.toString(),
                        report
                )
        );

        assertEquals(
                "UNSUPPORTED_AI_SUSPECT",
                exception.getErrorCode()
        );
    }

    // Test 10: Missing observed facts

    @Test
    void shouldRejectMissingObservedFacts() {

        ObjectNode response = createResponseNode();

        response.remove("observedFacts");

        assertRejected(response);
    }

    // Test 11: Invalid recommendation priority

    @Test
    void shouldRejectInvalidRecommendationPriority() {

        ObjectNode response = createResponseNode();

        ObjectNode recommendation =
                (ObjectNode) response
                        .get("recommendations")
                        .get(0);

        recommendation.put("priority", "UNKNOWN");

        assertRejected(response);
    }

    // Test 12: Missing recommendation description

    @Test
    void shouldRejectMissingRecommendationDescription() {

        ObjectNode response = createResponseNode();

        ObjectNode recommendation =
                (ObjectNode) response
                        .get("recommendations")
                        .get(0);

        recommendation.remove("description");

        assertRejected(response);
    }

    // Test 13: Low evidence quality

    @Test
    void shouldRestrictConfidenceForLowQualityEvidence() {

        RootCauseReport lowQualityReport =
                createReportWithEvidenceQuality("LOW");

        String json = objectMapper.writeValueAsString(
                AITestData.createAIResponse()
        );

        AIAnalysisResponse result =
                validator.validate(
                        json,
                        lowQualityReport
                );

        assertEquals(
                "LOW",
                result.confidence()
        );
    }

    // Test 14: Medium evidence quality

    @Test
    void shouldRestrictConfidenceForMediumQualityEvidence() {

        RootCauseReport mediumQualityReport =
                createReportWithEvidenceQuality("MEDIUM");

        String json = objectMapper.writeValueAsString(
                AITestData.createAIResponse()
        );

        AIAnalysisResponse result =
                validator.validate(
                        json,
                        mediumQualityReport
                );

        assertEquals(
                "MEDIUM",
                result.confidence()
        );
    }

    // Test 15: High evidence quality

    @Test
    void shouldPreserveHighConfidenceForHighQualityEvidence() {

        RootCauseReport highQualityReport =
                createReportWithEvidenceQuality("HIGH");

        String json = objectMapper.writeValueAsString(
                AITestData.createAIResponse()
        );

        AIAnalysisResponse result =
                validator.validate(
                        json,
                        highQualityReport
                );

        assertEquals(
                "HIGH",
                result.confidence()
        );
    }

    // Test 16: Excessive recommendations

    @Test
    void shouldRejectExcessiveRecommendations() {

        ObjectNode response = createResponseNode();

        AIRecommendation recommendation =
                AITestData.createAIResponse()
                        .recommendations()
                        .getFirst();

        List<AIRecommendation> recommendations =
                Collections.nCopies(
                        21,
                        recommendation
                );

        response.set(
                "recommendations",
                objectMapper.valueToTree(recommendations)
        );

        assertRejected(response);
    }

    // Test 17: Excessive observed facts

    @Test
    void shouldRejectExcessiveObservedFacts() {

        ObjectNode response = createResponseNode();

        List<String> observedFacts =
                Collections.nCopies(
                        31,
                        "Sample observed fact"
                );

        response.set(
                "observedFacts",
                objectMapper.valueToTree(observedFacts)
        );

        assertRejected(response);
    }

    // Test 18: Blank verification step

    @Test
    void shouldRejectBlankVerificationStep() {

        ObjectNode response = createResponseNode();

        ObjectNode recommendation =
                (ObjectNode) response
                        .get("recommendations")
                        .get(0);

        recommendation.put(
                "verificationStep",
                "   "
        );

        assertRejected(response);
    }

    // Helper method: Create valid JSON object

    private ObjectNode createResponseNode() {

        return objectMapper.valueToTree(
                AITestData.createAIResponse()
        );
    }

    // Helper method: Assert invalid response

    private void assertRejected(ObjectNode response) {

        assertThrows(
                AIProviderException.class,
                () -> validator.validate(
                        response.toString(),
                        report
                )
        );
    }

    // Helper method: Modify evidence quality

    private RootCauseReport createReportWithEvidenceQuality(
            String evidenceQuality
    ) {

        RootCauseReport original =
                AITestData.createRootCauseReport();

        return new RootCauseReport(
                original.analysisId(),
                original.baselineId(),
                original.baselineName(),
                original.endpoint(),
                original.regressionStatus(),
                original.analysisStatus(),
                evidenceQuality,
                original.baselineAverageLatency(),
                original.currentAverageLatency(),
                original.additionalRequestLatency(),
                original.regressionPercentage(),
                original.primaryCandidate(),
                original.methodRegressions(),
                original.baselineEvidence(),
                original.currentEvidence(),
                original.findings(),
                original.recommendations(),
                original.analysedAt()
        );
    }
}