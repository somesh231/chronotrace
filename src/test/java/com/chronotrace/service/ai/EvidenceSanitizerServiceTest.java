package com.chronotrace.service.ai;

import com.chronotrace.dto.ai.AIInputEvidence;
import com.chronotrace.dto.ai.RootCauseReport;
import com.chronotrace.fixture.AITestData;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EvidenceSanitizerServiceTest {

    private EvidenceSanitizerService sanitizer;

    @BeforeEach
    void setUp() {

        sanitizer = new EvidenceSanitizerService();
    }

    @Test
    void shouldPreserveAllowedEndpoint() {

        RootCauseReport report =
                AITestData.createRootCauseReport();

        AIInputEvidence evidence =
                sanitizer.sanitize(report);

        assertEquals(
                "/api/demo/orders",
                evidence.endpoint()
        );
    }

    @Test
    void shouldPreserveRegressionStatus() {

        AIInputEvidence evidence =
                sanitizer.sanitize(
                        AITestData.createRootCauseReport()
                );

        assertEquals(
                "FAILED",
                evidence.regressionStatus()
        );
    }

    @Test
    void shouldPreserveLatencyMeasurements() {

        AIInputEvidence evidence =
                sanitizer.sanitize(
                        AITestData.createRootCauseReport()
                );

        assertEquals(
                468.1,
                evidence.baselineAverageLatency(),
                0.001
        );

        assertEquals(
                971.15,
                evidence.currentAverageLatency(),
                0.001
        );
    }

    @Test
    void shouldPreservePrimaryCandidate() {

        AIInputEvidence evidence =
                sanitizer.sanitize(
                        AITestData.createRootCauseReport()
                );

        assertNotNull(evidence.primaryCandidate());

        assertEquals(
                AITestData.CLASS_NAME,
                evidence.primaryCandidate().className()
        );

        assertEquals(
                AITestData.METHOD_NAME,
                evidence.primaryCandidate().methodName()
        );
    }

    @Test
    void shouldPreserveEvidenceCoverage() {

        AIInputEvidence evidence =
                sanitizer.sanitize(
                        AITestData.createRootCauseReport()
                );

        assertEquals(
                100.0,
                evidence.baselineEvidenceCoverage(),
                0.001
        );

        assertEquals(
                100.0,
                evidence.currentEvidenceCoverage(),
                0.001
        );
    }

    @Test
    void shouldPreserveMethodRegressionMeasurements() {

        AIInputEvidence evidence =
                sanitizer.sanitize(
                        AITestData.createRootCauseReport()
                );

        assertFalse(
                evidence.methodRegressions().isEmpty()
        );

        assertEquals(
                500.5,
                evidence.methodRegressions()
                        .getFirst()
                        .additionalExecutionTime(),
                0.001
        );
    }

    @Test
    void shouldNotOmitSingleMethod() {

        AIInputEvidence evidence =
                sanitizer.sanitize(
                        AITestData.createRootCauseReport()
                );

        assertEquals(
                0,
                evidence.omittedMethodCount()
        );

        assertEquals(
                1,
                evidence.methodRegressions().size()
        );
    }
}