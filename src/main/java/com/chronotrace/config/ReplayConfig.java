package com.chronotrace.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class ReplayConfig {

    @Bean
    public HttpClient replayHttpClient() {

        return HttpClient.newBuilder()

                .connectTimeout(
                        Duration.ofSeconds(5)
                )

                .followRedirects(
                        HttpClient.Redirect.NEVER
                )

                .version(
                        HttpClient.Version.HTTP_1_1
                )

                .build();
    }
}