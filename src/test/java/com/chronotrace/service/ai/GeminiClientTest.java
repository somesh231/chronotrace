package com.chronotrace.service.ai;

import com.chronotrace.config.GeminiConfig;
import com.chronotrace.dto.ai.AIPrompt;
import com.chronotrace.dto.ai.GeminiResult;
import com.chronotrace.exception.AIProviderException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GeminiClientTest {

    @Mock
    private HttpClient httpClient;

    @Mock
    private GeminiConfig config;

    @Mock
    private HttpResponse<String> httpResponse;

    private GeminiClient geminiClient;

    private AIPrompt prompt;

    @BeforeEach
    void setUp() {

        geminiClient = new GeminiClient(
                httpClient,
                new ObjectMapper(),
                config
        );

        prompt = new AIPrompt(
                "analysis-test-001",
                "1.0.0",
                "Analyse performance evidence.",
                "The request latency increased.",
                60,
                15
        );
    }

    // Configure an enabled Gemini client.

    private void enableGemini() {

        lenient().when(config.isEnabled())
                .thenReturn(true);

        lenient().when(config.getApiKey())
                .thenReturn("test-api-key");

        lenient().when(config.getModel())
                .thenReturn("gemini-3.5-flash-lite");

        lenient().when(config.getTimeoutSeconds())
                .thenReturn(60);

        lenient().when(config.getMaxOutputTokens())
                .thenReturn(4096);

        lenient().when(config.getTemperature())
                .thenReturn(0.2);
    }

    private void mockResponse(
            int statusCode,
            String body
    ) throws Exception {

        when(httpResponse.statusCode())
                .thenReturn(statusCode);

        lenient().when(httpResponse.body())
                .thenReturn(body);

        when(httpClient.send(
                any(HttpRequest.class),
                eq(HttpResponse.BodyHandlers.ofString())
        )).thenReturn(httpResponse);
    }

    private String successfulResponse() {

        return """
                {
                  "candidates": [
                    {
                      "content": {
                        "parts": [
                          {
                            "text": "{\\"summary\\":\\"Performance regression detected\\"}"
                          }
                        ],
                        "role": "model"
                      },
                      "finishReason": "STOP"
                    }
                  ],
                  "usageMetadata": {
                    "promptTokenCount": 1647,
                    "candidatesTokenCount": 623,
                    "totalTokenCount": 2270
                  },
                  "modelVersion": "gemini-3.5-flash-lite"
                }
                """;
    }

    // Test 1: Successful response

    @Test
    void shouldGenerateAnalysisSuccessfully()
            throws Exception {

        enableGemini();

        mockResponse(
                200,
                successfulResponse()
        );

        GeminiResult result =
                geminiClient.generateAnalysis(prompt);

        assertNotNull(result);

        assertEquals(
                "gemini-3.5-flash-lite",
                result.model()
        );

        assertTrue(
                result.generatedText()
                        .contains("Performance regression detected")
        );

        assertEquals(1647, result.inputTokens());

        assertEquals(623, result.outputTokens());

        assertEquals(2270, result.totalTokens());

        assertTrue(result.responseTime() >= 0);
    }

    // Test 2: Verify HTTP request

    @Test
    void shouldSendCorrectHttpRequest()
            throws Exception {

        enableGemini();

        mockResponse(
                200,
                successfulResponse()
        );

        geminiClient.generateAnalysis(prompt);

        ArgumentCaptor<HttpRequest> captor =
                ArgumentCaptor.forClass(HttpRequest.class);

        verify(httpClient).send(
                captor.capture(),
                eq(HttpResponse.BodyHandlers.ofString())
        );

        HttpRequest request = captor.getValue();

        assertEquals("POST", request.method());

        assertEquals(
                "https://generativelanguage.googleapis.com"
                        + "/v1beta/models/"
                        + "gemini-3.5-flash-lite:generateContent",
                request.uri().toString()
        );

        assertEquals(
                "test-api-key",
                request.headers()
                        .firstValue("x-goog-api-key")
                        .orElseThrow()
        );

        assertEquals(
                "application/json",
                request.headers()
                        .firstValue("Content-Type")
                        .orElseThrow()
        );
    }

    // Test 3: Disabled Gemini

    @Test
    void shouldRejectDisabledGemini() {

        when(config.isEnabled())
                .thenReturn(false);

        AIProviderException exception =
                assertThrows(
                        AIProviderException.class,
                        () -> geminiClient.generateAnalysis(prompt)
                );

        assertEquals(
                "AI_DISABLED",
                exception.getErrorCode()
        );

        verifyNoInteractions(httpClient);
    }

    // Test 4: Invalid API credentials

    @Test
    void shouldHandleAuthenticationFailure()
            throws Exception {

        enableGemini();

        mockResponse(
                401,
                """
                {
                  "error": {
                    "message": "Invalid credentials"
                  }
                }
                """
        );

        assertProviderError(
                "AUTHENTICATION_FAILED"
        );
    }

    // Test 5: Rate limit

    @Test
    void shouldHandleRateLimit()
            throws Exception {

        enableGemini();

        mockResponse(
                429,
                """
                {
                  "error": {
                    "message": "Quota exceeded"
                  }
                }
                """
        );

        assertProviderError(
                "RATE_LIMIT_EXCEEDED"
        );
    }

    // Test 6: Model unavailable

    @Test
    void shouldHandleUnavailableModel()
            throws Exception {

        enableGemini();

        mockResponse(404, "{}");

        assertProviderError(
                "MODEL_NOT_AVAILABLE"
        );
    }

    // Test 7: Invalid request

    @Test
    void shouldHandleInvalidRequest()
            throws Exception {

        enableGemini();

        mockResponse(400, "{}");

        assertProviderError(
                "INVALID_REQUEST"
        );
    }

    // Test 8: Provider unavailable

    @Test
    void shouldHandleProviderFailure()
            throws Exception {

        enableGemini();

        mockResponse(503, "{}");

        assertProviderError(
                "PROVIDER_UNAVAILABLE"
        );
    }

    // Test 9: Network failure

    @Test
    void shouldHandleNetworkFailure()
            throws Exception {

        enableGemini();

        when(httpClient.send(
                any(HttpRequest.class),
                eq(HttpResponse.BodyHandlers.ofString())
        )).thenThrow(
                new IOException("Connection failed")
        );

        assertProviderError(
                "NETWORK_ERROR"
        );
    }

    // Test 10: Request timeout

    @Test
    void shouldHandleRequestTimeout()
            throws Exception {

        enableGemini();

        when(httpClient.send(
                any(HttpRequest.class),
                eq(HttpResponse.BodyHandlers.ofString())
        )).thenThrow(
                new HttpTimeoutException("Request timed out")
        );

        assertProviderError(
                "REQUEST_TIMEOUT"
        );
    }

    // Test 11: Invalid provider JSON

    @Test
    void shouldRejectInvalidProviderJson()
            throws Exception {

        enableGemini();

        mockResponse(
                200,
                "{invalid-json"
        );

        assertProviderError(
                "INVALID_AI_RESPONSE"
        );
    }

    // Test 12: Incomplete response

    @Test
    void shouldRejectIncompleteResponse()
            throws Exception {

        enableGemini();

        mockResponse(
                200,
                """
                {
                  "candidates": [
                    {
                      "content": {
                        "parts": [
                          {
                            "text": "Incomplete response"
                          }
                        ]
                      },
                      "finishReason": "MAX_TOKENS"
                    }
                  ]
                }
                """
        );

        assertProviderError(
                "INCOMPLETE_AI_RESPONSE"
        );
    }

    private void assertProviderError(
            String expectedErrorCode
    ) {

        AIProviderException exception =
                assertThrows(
                        AIProviderException.class,
                        () -> geminiClient.generateAnalysis(prompt)
                );

        assertEquals(
                expectedErrorCode,
                exception.getErrorCode()
        );
    }
}