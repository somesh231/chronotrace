package com.chronotrace.service.ai;

import com.chronotrace.dto.ai.AIPrompt;
import com.chronotrace.fixture.AITestData;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.*;

class PromptBuilderServiceTest {

    private PromptBuilderService promptBuilder;

    @BeforeEach
    void setUp() {

        EvidenceSanitizerService sanitizer =
                new EvidenceSanitizerService();

        ObjectMapper objectMapper =
                new ObjectMapper();

        promptBuilder = new PromptBuilderService(
                sanitizer,
                objectMapper
        );
    }

    @Test
    void shouldGeneratePromptSuccessfully() {

        AIPrompt prompt =
                promptBuilder.buildPrompt(
                        AITestData.createRootCauseReport()
                );

        assertNotNull(prompt);

        assertNotNull(prompt.systemPrompt());

        assertNotNull(prompt.userPrompt());

        assertFalse(prompt.systemPrompt().isBlank());

        assertFalse(prompt.userPrompt().isBlank());
    }

    @Test
    void shouldPreserveAnalysisId() {

        AIPrompt prompt =
                promptBuilder.buildPrompt(
                        AITestData.createRootCauseReport()
                );

        assertEquals(
                AITestData.ANALYSIS_ID,
                prompt.analysisId()
        );
    }

    @Test
    void shouldContainEndpointInUserPrompt() {

        AIPrompt prompt =
                promptBuilder.buildPrompt(
                        AITestData.createRootCauseReport()
                );

        assertTrue(
                prompt.userPrompt().contains(
                        "/api/demo/orders"
                )
        );
    }

    @Test
    void shouldContainPrimaryCandidate() {

        AIPrompt prompt =
                promptBuilder.buildPrompt(
                        AITestData.createRootCauseReport()
                );

        assertTrue(
                prompt.userPrompt().contains(
                        AITestData.CLASS_NAME
                )
        );

        assertTrue(
                prompt.userPrompt().contains(
                        AITestData.METHOD_NAME
                )
        );
    }

    @Test
    void shouldContainEvidenceDelimiters() {

        AIPrompt prompt =
                promptBuilder.buildPrompt(
                        AITestData.createRootCauseReport()
                );

        assertTrue(
                prompt.userPrompt().contains(
                        "<performance_evidence>"
                )
        );

        assertTrue(
                prompt.userPrompt().contains(
                        "</performance_evidence>"
                )
        );
    }

    @Test
    void shouldCalculateInputCharactersCorrectly() {

        AIPrompt prompt =
                promptBuilder.buildPrompt(
                        AITestData.createRootCauseReport()
                );

        int expectedCharacters =
                prompt.systemPrompt().length()
                        + prompt.userPrompt().length();

        assertEquals(
                expectedCharacters,
                prompt.inputCharacters()
        );
    }

    @Test
    void shouldEstimateInputTokensCorrectly() {

        AIPrompt prompt =
                promptBuilder.buildPrompt(
                        AITestData.createRootCauseReport()
                );

        int expectedTokens =
                (int) Math.ceil(
                        prompt.inputCharacters() / 4.0
                );

        assertEquals(
                expectedTokens,
                prompt.estimatedInputTokens()
        );
    }

    @Test
    void shouldNotExposeInternalIdentifiers() {

        AIPrompt prompt =
                promptBuilder.buildPrompt(
                        AITestData.createRootCauseReport()
                );

        assertFalse(
                prompt.userPrompt().contains(
                        AITestData.BASELINE_ID
                )
        );

        assertFalse(
                prompt.userPrompt().contains(
                        AITestData.BENCHMARK_ID
                )
        );

        assertFalse(
                prompt.userPrompt().contains(
                        AITestData.ANALYSIS_ID
                )
        );
    }
}