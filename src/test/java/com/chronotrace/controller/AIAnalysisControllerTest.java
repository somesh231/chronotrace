package com.chronotrace.controller;

import com.chronotrace.dto.ai.*;
import com.chronotrace.fixture.AITestData;
import com.chronotrace.service.ai.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AIAnalysisControllerTest {

    @Mock
    private EvidenceCollectionService evidenceCollectionService;

    @Mock
    private RootCauseAnalysisService rootCauseAnalysisService;

    @Mock
    private PromptBuilderService promptBuilderService;

    @Mock
    private AIAnalysisService aiAnalysisService;

    @Mock
    private AIAnalysisHistoryService historyService;

    @InjectMocks
    private AIAnalysisController controller;

    private MockMvc mockMvc;

    private static final String BASE_URL = "/api/ai";

    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .build();
    }

    // Test 1: Retrieve trace evidence

    @Test
    void shouldReturnTraceEvidence() throws Exception {

        String traceId = "trace-test-001";

        MethodEvidence method = new MethodEvidence(
                AITestData.CLASS_NAME,
                AITestData.METHOD_NAME,
                1,
                703L,
                703L,
                703.0,
                703.0,
                703L,
                0,
                72.40
        );

        TraceEvidence evidence = new TraceEvidence(
                traceId,
                "GET",
                AITestData.ENDPOINT,
                200,
                971L,
                true,
                false,
                null,
                Instant.parse("2026-12-20T10:00:00Z"),
                1,
                1,
                0,
                0,
                703L,
                268L,
                72.40,
                method,
                List.of(method),
                List.of()
        );

        when(evidenceCollectionService.collectEvidence(traceId))
                .thenReturn(evidence);

        mockMvc.perform(
                        get(BASE_URL + "/evidence/{traceId}", traceId)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.traceId").value(traceId))
                .andExpect(jsonPath("$.totalExecutionTime").value(971))
                .andExpect(jsonPath("$.slowRequest").value(true))
                .andExpect(jsonPath("$.topBottleneck.methodName")
                        .value("fetchOrders"));

        verify(evidenceCollectionService)
                .collectEvidence(traceId);
    }

    // Test 2: Root cause analysis

    @Test
    void shouldReturnRootCauseReport() throws Exception {

        when(rootCauseAnalysisService.analyseRegression(
                AITestData.BASELINE_ID,
                AITestData.BENCHMARK_ID
        )).thenReturn(
                AITestData.createRootCauseReport()
        );

        mockMvc.perform(
                        get(BASE_URL + "/root-cause")
                                .param("baselineId", AITestData.BASELINE_ID)
                                .param("benchmarkId", AITestData.BENCHMARK_ID)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.regressionStatus")
                        .value("FAILED"))
                .andExpect(jsonPath("$.analysisStatus")
                        .value("CANDIDATE_IDENTIFIED"))
                .andExpect(jsonPath("$.primaryCandidate.methodName")
                        .value("fetchOrders"))
                .andExpect(jsonPath("$.additionalRequestLatency")
                        .value(503.05));
    }

    // Test 3: Prompt preview

    @Test
    void shouldReturnPromptPreview() throws Exception {

        RootCauseReport report =
                AITestData.createRootCauseReport();

        AIPrompt prompt = new AIPrompt(
                AITestData.ANALYSIS_ID,
                "1.0.0",
                "System prompt",
                "User prompt",
                24,
                6
        );

        when(rootCauseAnalysisService.analyseRegression(
                AITestData.BASELINE_ID,
                AITestData.BENCHMARK_ID
        )).thenReturn(report);

        when(promptBuilderService.buildPrompt(report))
                .thenReturn(prompt);

        mockMvc.perform(
                        get(BASE_URL + "/prompt-preview")
                                .param("baselineId", AITestData.BASELINE_ID)
                                .param("benchmarkId", AITestData.BENCHMARK_ID)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.promptVersion")
                        .value("1.0.0"))
                .andExpect(jsonPath("$.systemPrompt")
                        .value("System prompt"))
                .andExpect(jsonPath("$.estimatedInputTokens")
                        .value(6));
    }

    // Test 4: Generate AI analysis

    @Test
    void shouldGenerateAIAnalysis() throws Exception {

        when(aiAnalysisService.generateAnalysis(
                AITestData.BASELINE_ID,
                AITestData.BENCHMARK_ID,
                false
        )).thenReturn(
                AITestData.createAIAnalysisResult()
        );

        mockMvc.perform(
                        post(BASE_URL + "/analyse")
                                .param("baselineId", AITestData.BASELINE_ID)
                                .param("benchmarkId", AITestData.BENCHMARK_ID)
                )
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.source").value("LLM"))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.totalTokens").value(2270))
                .andExpect(jsonPath("$.analysis.primarySuspect")
                        .value(AITestData.PRIMARY_SUSPECT));

        verify(aiAnalysisService).generateAnalysis(
                AITestData.BASELINE_ID,
                AITestData.BENCHMARK_ID,
                false
        );
    }

    // Test 5: Force refresh

    @Test
    void shouldSupportForceRefresh() throws Exception {

        when(aiAnalysisService.generateAnalysis(
                AITestData.BASELINE_ID,
                AITestData.BENCHMARK_ID,
                true
        )).thenReturn(
                AITestData.createAIAnalysisResult()
        );

        mockMvc.perform(
                        post(BASE_URL + "/analyse")
                                .param("baselineId", AITestData.BASELINE_ID)
                                .param("benchmarkId", AITestData.BENCHMARK_ID)
                                .param("forceRefresh", "true")
                )
                .andExpect(status().isOk());

        verify(aiAnalysisService).generateAnalysis(
                AITestData.BASELINE_ID,
                AITestData.BENCHMARK_ID,
                true
        );
    }

    // Test 6: Missing baseline ID

    @Test
    void shouldRejectMissingBaselineId() throws Exception {

        mockMvc.perform(
                        post(BASE_URL + "/analyse")
                                .param("benchmarkId", AITestData.BENCHMARK_ID)
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(aiAnalysisService);
    }

    // Test 7: Missing benchmark ID

    @Test
    void shouldRejectMissingBenchmarkId() throws Exception {

        mockMvc.perform(
                        post(BASE_URL + "/analyse")
                                .param("baselineId", AITestData.BASELINE_ID)
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(aiAnalysisService);
    }

    // Test 8: Invalid forceRefresh value

    @Test
    void shouldRejectInvalidForceRefresh() throws Exception {

        mockMvc.perform(
                        post(BASE_URL + "/analyse")
                                .param("baselineId", AITestData.BASELINE_ID)
                                .param("benchmarkId", AITestData.BENCHMARK_ID)
                                .param("forceRefresh", "invalid")
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(aiAnalysisService);
    }

    // Test 9: Retrieve analysis history

    @Test
    void shouldReturnAnalysisHistory() throws Exception {

        when(historyService.getHistory())
                .thenReturn(List.of(createHistoryResponse()));

        mockMvc.perform(
                        get(BASE_URL + "/history")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].analysisId")
                        .value(AITestData.ANALYSIS_ID))
                .andExpect(jsonPath("$[0].source").value("LLM"))
                .andExpect(jsonPath("$[0].cacheValid").value(true));
    }

    // Test 10: Retrieve individual analysis

    @Test
    void shouldReturnAnalysisById() throws Exception {

        when(historyService.getAnalysis(AITestData.ANALYSIS_ID))
                .thenReturn(AITestData.createAIAnalysisResult());

        mockMvc.perform(
                        get(
                                BASE_URL + "/history/{analysisId}",
                                AITestData.ANALYSIS_ID
                        )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.analysisId")
                        .value(AITestData.ANALYSIS_ID))
                .andExpect(jsonPath("$.provider")
                        .value("GOOGLE_GEMINI"));
    }

    // Test 11: Missing analysis

    @Test
    void shouldReturn404ForMissingAnalysis() throws Exception {

        when(historyService.getAnalysis("missing-id"))
                .thenThrow(
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Analysis not found"
                        )
                );

        mockMvc.perform(
                        get(BASE_URL + "/history/{analysisId}", "missing-id")
                )
                .andExpect(status().isNotFound());
    }

    // Test 12: History by benchmark

    @Test
    void shouldReturnHistoryByBenchmark() throws Exception {

        when(historyService.getHistoryByBenchmark(
                AITestData.BENCHMARK_ID
        )).thenReturn(
                List.of(createHistoryResponse())
        );

        mockMvc.perform(
                        get(
                                BASE_URL + "/history/benchmark/{benchmarkId}",
                                AITestData.BENCHMARK_ID
                        )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].benchmarkId")
                        .value(AITestData.BENCHMARK_ID));
    }

    // Test 13: AI usage statistics

    @Test
    void shouldReturnAIUsageStatistics() throws Exception {

        AIUsageStats stats = new AIUsageStats(
                3L,
                2L,
                1L,
                7L,
                3294L,
                1246L,
                4540L,
                15890L,
                70.0,
                4569.0
        );

        when(historyService.getUsageStats())
                .thenReturn(stats);

        mockMvc.perform(
                        get(BASE_URL + "/usage")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAnalyses").value(3))
                .andExpect(jsonPath("$.llmAnalyses").value(2))
                .andExpect(jsonPath("$.cacheHits").value(7))
                .andExpect(jsonPath("$.totalTokens").value(4540))
                .andExpect(jsonPath("$.estimatedTokensSaved").value(15890))
                .andExpect(jsonPath("$.cacheHitRate").value(70.0));
    }

    // Test 14: Invalidate cache

    @Test
    void shouldInvalidateCache() throws Exception {

        mockMvc.perform(
                        delete(
                                BASE_URL + "/cache/{analysisId}",
                                AITestData.ANALYSIS_ID
                        )
                )
                .andExpect(status().isNoContent());

        verify(historyService)
                .invalidateCache(AITestData.ANALYSIS_ID);
    }

    // Test 15: Invalidate nonexistent cache

    @Test
    void shouldReturn404WhenInvalidatingMissingCache()
            throws Exception {

        doThrow(
                new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Analysis not found"
                )
        ).when(historyService)
                .invalidateCache("missing-id");

        mockMvc.perform(
                        delete(BASE_URL + "/cache/{analysisId}", "missing-id")
                )
                .andExpect(status().isNotFound());
    }

    // Test 16: Unsupported HTTP method

    @Test
    void shouldRejectUnsupportedHttpMethod() throws Exception {

        mockMvc.perform(
                        get(BASE_URL + "/analyse")
                                .param("baselineId", AITestData.BASELINE_ID)
                                .param("benchmarkId", AITestData.BENCHMARK_ID)
                )
                .andExpect(status().isMethodNotAllowed());

        verifyNoInteractions(aiAnalysisService);
    }

    // Reusable history fixture

    private AIAnalysisHistoryResponse createHistoryResponse() {

        return new AIAnalysisHistoryResponse(
                AITestData.ANALYSIS_ID,
                AITestData.BASELINE_ID,
                AITestData.BENCHMARK_ID,
                AITestData.ENDPOINT,
                "LLM",
                "GOOGLE_GEMINI",
                "gemini-3.5-flash-lite",
                "COMPLETED",
                "1.0.0",
                1647,
                623,
                2270,
                4569L,
                7L,
                true,
                null,
                Instant.parse("2026-12-20T10:00:00Z"),
                Instant.parse("2026-12-20T10:05:00Z")
        );
    }
}