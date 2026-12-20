package com.chronotrace.controller;

import com.chronotrace.dto.BenchmarkRequest;
import com.chronotrace.dto.BenchmarkResponse;
import com.chronotrace.dto.BenchmarkStatistics;
import com.chronotrace.service.BenchmarkHistoryService;
import com.chronotrace.service.BenchmarkService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet
        .request.MockMvcRequestBuilders.*;

import static org.springframework.test.web.servlet
        .result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class BenchmarkControllerTest {

    @Mock
    private BenchmarkService benchmarkService;

    @Mock
    private BenchmarkHistoryService historyService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {

        BenchmarkController controller =
                new BenchmarkController(
                        benchmarkService,
                        historyService
                );

        mockMvc = MockMvcBuilders

                .standaloneSetup(controller)

                .build();
    }

    @Test
    void shouldExecuteAndSaveBenchmark()
            throws Exception {

        BenchmarkResponse response = createResponse();

        when(benchmarkService.runBenchmark(
                any(BenchmarkRequest.class)
        )).thenReturn(response);

        when(historyService.saveBenchmark(response))

                .thenReturn(response);

        String requestBody = """
                {
                    "endpoint": "/api/demo/orders",
                    "iterations": 20,
                    "warmupRuns": 3
                }
                """;

        mockMvc.perform(

                        post("/api/benchmarks/run")

                                .contentType(MediaType.APPLICATION_JSON)

                                .content(requestBody)

                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.benchmarkId")
                        .value("benchmark-1"))

                .andExpect(jsonPath("$.status")
                        .value("COMPLETED"))

                .andExpect(jsonPath("$.statistics.average")
                        .value(450.0));

        verify(benchmarkService).runBenchmark(
                new BenchmarkRequest(
                        "/api/demo/orders",
                        20,
                        3
                )
        );

        verify(historyService).saveBenchmark(response);
    }

    @Test
    void shouldReturnBenchmarkHistory()
            throws Exception {

        when(historyService.getHistory())

                .thenReturn(List.of(createResponse()));

        mockMvc.perform(

                        get("/api/benchmarks/history")

                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.length()")
                        .value(1))

                .andExpect(jsonPath("$[0].benchmarkId")
                        .value("benchmark-1"));
    }

    @Test
    void shouldReturnBenchmarkById()
            throws Exception {

        when(historyService.getBenchmark("benchmark-1"))

                .thenReturn(createResponse());

        mockMvc.perform(

                        get("/api/benchmarks/history/benchmark-1")

                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.benchmarkId")
                        .value("benchmark-1"));
    }

    @Test
    void shouldReturnHistoryByEndpoint()
            throws Exception {

        when(historyService.getHistoryByEndpoint(
                "/api/demo/orders"
        )).thenReturn(List.of(createResponse()));

        mockMvc.perform(

                        get("/api/benchmarks/history/endpoint")

                                .param(
                                        "endpoint",
                                        "/api/demo/orders"
                                )

                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$[0].endpoint")
                        .value("/api/demo/orders"));
    }

    private BenchmarkResponse createResponse() {

        BenchmarkStatistics statistics =
                new BenchmarkStatistics(

                        20,
                        20,
                        0,
                        20,
                        100.0,
                        0.0,
                        450.0,
                        440L,
                        470L,
                        450.0,
                        465.0,
                        469.0,
                        5.0
                );

        return new BenchmarkResponse(

                "benchmark-1",

                "/api/demo/orders",

                "GET",

                20,

                3,

                0,

                Instant.now(),

                Instant.now(),

                10000L,

                "COMPLETED",

                statistics,

                List.of()
        );
    }
}