package com.chronotrace.service.ai;

import com.chronotrace.config.GeminiConfig;

import com.chronotrace.dto.ai.AIPrompt;
import com.chronotrace.dto.ai.GeminiResult;

import com.chronotrace.exception.AIProviderException;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;

import java.time.Duration;

import java.util.List;
import java.util.Map;
import java.util.concurrent.Semaphore;

@Service
public class GeminiClient {

    private static final String BASE_URL =

            "https://generativelanguage.googleapis.com/v1beta/models/";


    private final HttpClient httpClient;

    private final ObjectMapper objectMapper;

    private final GeminiConfig config;

    private final Semaphore requestSlot = new Semaphore(1);


    public GeminiClient(

            @Qualifier("geminiHttpClient")
            HttpClient httpClient,

            ObjectMapper objectMapper,

            GeminiConfig config

    ) {

        this.httpClient = httpClient;

        this.objectMapper = objectMapper;

        this.config = config;
    }


    public GeminiResult generateAnalysis(AIPrompt prompt) {

        validateConfiguration();


        if (!requestSlot.tryAcquire()) {

            throw new AIProviderException(

                    "AI_BUSY",

                    "Another AI analysis is currently running."

            );
        }


        try {

            return executeRequest(prompt);

        } finally {

            requestSlot.release();
        }
    }


    private GeminiResult executeRequest(AIPrompt prompt) {

        long startTime = System.nanoTime();


        // Construct the Gemini request body.

        Map<String, Object> requestBody = Map.of(

                "systemInstruction",

                Map.of(

                        "parts",

                        List.of(

                                Map.of(

                                        "text",

                                        prompt.systemPrompt()

                                )

                        )

                ),

                "contents",

                List.of(

                        Map.of(

                                "role", "user",

                                "parts",

                                List.of(

                                        Map.of(

                                                "text",

                                                prompt.userPrompt()

                                        )

                                )

                        )

                ),

                "generationConfig",

                Map.of(

                        "temperature",

                        config.getTemperature(),

                        "maxOutputTokens",

                        config.getMaxOutputTokens(),

                        "responseMimeType",

                        "application/json"

                )

        );


        String jsonBody =
                objectMapper.writeValueAsString(requestBody);


        String endpoint = BASE_URL

                + config.getModel()

                + ":generateContent";


        HttpRequest request = HttpRequest.newBuilder()

                .uri(URI.create(endpoint))

                .timeout(

                        Duration.ofSeconds(

                                config.getTimeoutSeconds()

                        )

                )

                .header(

                        "Content-Type",

                        "application/json"

                )

                .header(

                        "x-goog-api-key",

                        config.getApiKey()

                )

                .POST(

                        HttpRequest.BodyPublishers.ofString(jsonBody)

                )

                .build();


        try {

            HttpResponse<String> response = httpClient.send(

                    request,

                    HttpResponse.BodyHandlers.ofString()

            );


            validateHttpStatus(response.statusCode());


            long responseTime =

                    (System.nanoTime() - startTime)

                            / 1_000_000;


            return parseResponse(

                    response.body(),

                    responseTime

            );


        } catch (HttpTimeoutException exception) {

            throw new AIProviderException(

                    "REQUEST_TIMEOUT",

                    "Gemini did not respond within the configured timeout."

            );

        } catch (IOException exception) {

            throw new AIProviderException(

                    "NETWORK_ERROR",

                    "Unable to communicate with Gemini."

            );

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            throw new AIProviderException(

                    "REQUEST_INTERRUPTED",

                    "The AI request was interrupted."

            );
        }
    }


    private GeminiResult parseResponse(

            String responseBody,

            long responseTime

    ) {

        JsonNode root;

        try {

            root = objectMapper.readTree(responseBody);

        } catch (RuntimeException exception) {

            throw new AIProviderException(

                    "INVALID_AI_RESPONSE",

                    "Gemini returned an invalid JSON response."

            );
        }


        JsonNode candidates = root.path("candidates");


        if (!candidates.isArray() || candidates.isEmpty()) {

            throw new AIProviderException(

                    "EMPTY_AI_RESPONSE",

                    "Gemini did not return an analysis candidate."

            );
        }


        JsonNode candidate = candidates.get(0);


        String finishReason = candidate

                .path("finishReason")

                .asText("UNKNOWN");


        if (!"STOP".equals(finishReason)) {

            throw new AIProviderException(

                    "INCOMPLETE_AI_RESPONSE",

                    "Gemini did not complete the response successfully."

            );
        }


        JsonNode parts = candidate

                .path("content")

                .path("parts");


        StringBuilder generatedText =
                new StringBuilder();


        for (JsonNode part : parts) {

            // Exclude internal thought parts, if present.

            if (part.path("thought").asBoolean(false)) {

                continue;
            }


            JsonNode text = part.path("text");

            if (text.isTextual()) {

                generatedText.append(text.asText());
            }
        }


        if (generatedText.toString().isBlank()) {

            throw new AIProviderException(

                    "EMPTY_AI_RESPONSE",

                    "Gemini returned no usable analysis text."

            );
        }


        JsonNode usage = root.path("usageMetadata");


        return new GeminiResult(

                root.path("modelVersion")
                        .asText(config.getModel()),

                generatedText.toString(),

                readTokenCount(usage, "promptTokenCount"),

                readTokenCount(usage, "candidatesTokenCount"),

                readTokenCount(usage, "totalTokenCount"),

                responseTime

        );
    }


    private Integer readTokenCount(

            JsonNode usage,

            String field

    ) {

        JsonNode value = usage.path(field);

        return value.isIntegralNumber()

                ? value.asInt()

                : null;
    }


    private void validateConfiguration() {

        System.out.println("Gemini enabled: " + config.isEnabled());
        System.out.println(
                "Gemini API key configured: "
                        + (config.getApiKey() != null
                        && !config.getApiKey().isBlank())
        );
        if (!config.isEnabled()) {

            throw new AIProviderException(

                    "AI_DISABLED",

                    "External AI integration is disabled."

            );
        }


        if (config.getApiKey() == null

                || config.getApiKey().isBlank()) {

            throw new AIProviderException(

                    "API_KEY_MISSING",

                    "Gemini API key is not configured."

            );
        }


        if (config.getModel() == null

                || !config.getModel().matches("[a-zA-Z0-9._-]+")) {

            throw new AIProviderException(

                    "INVALID_MODEL",

                    "Gemini model configuration is invalid."

            );
        }
    }


    private void validateHttpStatus(int statusCode) {

        if (statusCode >= 200 && statusCode < 300) {

            return;
        }


        switch (statusCode) {

            case 400 -> throw new AIProviderException(

                    "INVALID_REQUEST",

                    "Gemini rejected the request."

            );

            case 401, 403 -> throw new AIProviderException(

                    "AUTHENTICATION_FAILED",

                    "Gemini authentication or permission check failed."

            );

            case 404 -> throw new AIProviderException(

                    "MODEL_NOT_AVAILABLE",

                    "The configured Gemini model is unavailable."

            );

            case 429 -> throw new AIProviderException(

                    "RATE_LIMIT_EXCEEDED",

                    "Gemini API rate limit or quota has been reached."

            );

            default -> throw new AIProviderException(

                    "PROVIDER_UNAVAILABLE",

                    "Gemini returned HTTP status " + statusCode

            );
        }
    }
}