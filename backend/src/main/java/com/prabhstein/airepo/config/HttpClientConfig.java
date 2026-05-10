package com.prabhstein.airepo.config;

import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
class HttpClientConfig {
    @Bean
    RestClient openAiRestClient(AppProperties properties, RestTemplateBuilder builder) {
        Duration timeout = Duration.ofSeconds(properties.openai().timeoutSeconds());
        return RestClient.builder(builder
                        .setConnectTimeout(timeout)
                        .setReadTimeout(timeout)
                        .build())
                .baseUrl(properties.openai().baseUrl())
                .defaultHeader("Authorization", "Bearer " + properties.openai().apiKey())
                .build();
    }
}
