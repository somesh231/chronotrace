package com.chronotrace.service;

import com.chronotrace.dto.BenchmarkRequest;
import com.chronotrace.dto.BenchmarkResponse;
import com.chronotrace.entity.RequestTrace;
import com.chronotrace.repository.RequestTraceRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BenchmarkServiceTest {

    @Mock
    private HttpClient replayHttpClient;

    @Mock
    private RequestTraceRepository requestTraceRepository;

    @Mock
    private HttpResponse<Void> httpResponse;

    @InjectMocks
    private BenchmarkService benchmarkService;

    @Test
    void shouldRejectInvalidEndpoint() {

        BenchmarkRequest request =
                new BenchmarkRequest(
                        "/api/traces",
                        20,
                        3
                );

        ResponseStatusException exception = assertThrows(

                ResponseStatusException.class,

                () -> benchmarkService.runBenchmark(request)
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        verifyNoInteractions(replayHttpClient);
    }

    @Test
    void shouldRejectZeroIterations() {

        BenchmarkRequest request =
                new BenchmarkRequest(
                        "/api/demo/orders",
                        0,
                        3
                );

        assertThrows(
                ResponseStatusException.class,
                () -> benchmarkService.runBenchmark(request)
        );
    }

    @Test
    void shouldRejectExcessiveIterations() {

        BenchmarkRequest request =
                new BenchmarkRequest(
                        "/api/demo/orders",
                        101,
                        3
                );

        assertThrows(
                ResponseStatusException.class,
                () -> benchmarkService.runBenchmark(request)
        );
    }

    @Test
    void shouldRejectInvalidWarmupCount() {

        BenchmarkRequest request =
                new BenchmarkRequest(
                        "/api/demo/orders",
                        20,
                        11
                );

        assertThrows(
                ResponseStatusException.class,
                () -> benchmarkService.runBenchmark(request)
        );
    }

    @Test
    void shouldExecuteSuccessfulBenchmark()
            throws Exception {

        mockHttpResponse(200, "trace-1");

        RequestTrace trace = RequestTrace.builder()

                .traceId("trace-1")

                .executionTime(450L)

                .responseStatus(200)

                .failed(false)

                .build();

        when(requestTraceRepository.findByTraceId("trace-1"))

                .thenReturn(Optional.of(trace));

        BenchmarkRequest request =
                new BenchmarkRequest(
                        "/api/demo/orders",
                        5,
                        2
                );

        BenchmarkResponse response =
                benchmarkService.runBenchmark(request);

        assertEquals("COMPLETED", response.status());

        assertEquals(5, response.samples().size());

        assertEquals(
                5,
                response.statistics().successfulRequests()
        );

        assertEquals(
                450.0,
                response.statistics().average(),
                0.001
        );

        assertEquals(
                100.0,
                response.statistics().successRate(),
                0.001
        );

        // Five measured requests + two warm-up requests.

        verify(replayHttpClient, times(7)).send(

                any(HttpRequest.class),

                org.mockito.ArgumentMatchers
                        .<HttpResponse.BodyHandler<Void>>any()
        );
    }

    @Test
    void shouldHandleFailedRequests()
            throws Exception {

        mockHttpResponse(500, "failed-trace");

        RequestTrace trace = RequestTrace.builder()

                .traceId("failed-trace")

                .executionTime(100L)

                .responseStatus(500)

                .failed(true)

                .build();

        when(requestTraceRepository.findByTraceId(
                "failed-trace"
        )).thenReturn(Optional.of(trace));

        BenchmarkRequest request =
                new BenchmarkRequest(
                        "/api/demo/error",
                        3,
                        0
                );

        BenchmarkResponse response =
                benchmarkService.runBenchmark(request);

        assertEquals("FAILED", response.status());

        assertEquals(
                3,
                response.statistics().failedRequests()
        );

        assertEquals(
                0.0,
                response.statistics().successRate(),
                0.001
        );

        assertNull(response.statistics().average());
    }

    @Test
    void shouldHandleNetworkFailure()
            throws Exception {

        when(replayHttpClient.send(

                any(HttpRequest.class),

                org.mockito.ArgumentMatchers
                        .<HttpResponse.BodyHandler<Void>>any()

        )).thenThrow(new IOException("Connection failed"));

        BenchmarkRequest request =
                new BenchmarkRequest(
                        "/api/demo/orders",
                        3,
                        0
                );

        BenchmarkResponse response =
                benchmarkService.runBenchmark(request);

        assertEquals("FAILED", response.status());

        assertEquals(
                3,
                response.statistics().failedRequests()
        );

        assertNull(response.statistics().average());
    }

    @Test
    void shouldHandleMissingTraceId()
            throws Exception {

        when(httpResponse.statusCode()).thenReturn(200);

        HttpHeaders headers = HttpHeaders.of(
                Map.of(),
                (name, value) -> true
        );

        when(httpResponse.headers()).thenReturn(headers);

        when(replayHttpClient.send(

                any(HttpRequest.class),

                org.mockito.ArgumentMatchers
                        .<HttpResponse.BodyHandler<Void>>any()

        )).thenReturn(httpResponse);

        BenchmarkRequest request =
                new BenchmarkRequest(
                        "/api/demo/fast",
                        3,
                        0
                );

        BenchmarkResponse response =
                benchmarkService.runBenchmark(request);

        assertEquals(
                "COMPLETED_WITH_ERRORS",
                response.status()
        );

        assertEquals(
                3,
                response.statistics().successfulRequests()
        );

        assertEquals(
                0,
                response.statistics().measuredRequests()
        );

        assertNull(response.statistics().average());

        verifyNoInteractions(requestTraceRepository);
    }

    private void mockHttpResponse(

            int status,

            String traceId

    ) throws Exception {

        HttpHeaders headers = HttpHeaders.of(

                Map.of("X-Trace-Id", List.of(traceId)),

                (name, value) -> true
        );

        when(httpResponse.statusCode()).thenReturn(status);

        when(httpResponse.headers()).thenReturn(headers);

        when(replayHttpClient.send(

                any(HttpRequest.class),

                org.mockito.ArgumentMatchers
                        .<HttpResponse.BodyHandler<Void>>any()

        )).thenReturn(httpResponse);
    }
}