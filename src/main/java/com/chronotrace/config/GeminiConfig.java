package com.chronotrace.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class GeminiConfig {

    @Value("${chronotrace.ai.gemini.enabled}")
    private boolean enabled;

    @Value("${chronotrace.ai.gemini.api-key}")
    private String apiKey;

    @Value("${chronotrace.ai.gemini.model}")
    private String model;

    @Value("${chronotrace.ai.gemini.timeout-seconds}")
    private int timeoutSeconds;

    @Value("${chronotrace.ai.gemini.max-output-tokens}")
    private int maxOutputTokens;

    @Value("${chronotrace.ai.gemini.temperature}")
    private double temperature;


    @Bean("geminiHttpClient")
    public HttpClient geminiHttpClient() {

        return HttpClient.newBuilder()

                .connectTimeout(Duration.ofSeconds(10))

                .followRedirects(HttpClient.Redirect.NEVER)

                .build();
    }


    public boolean isEnabled() {
        return enabled;
    }

    public String getApiKey() {
        return apiKey;
    }

    public String getModel() {
        return model;
    }

    public int getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public int getMaxOutputTokens() {
        return maxOutputTokens;
    }

    public double getTemperature() {
        return temperature;
    }
}