package com.prabhstein.airepo.config;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Tracer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class TracingConfig {
    @Bean
    Tracer platformTracer(OpenTelemetry openTelemetry) {
        return openTelemetry.getTracer("ai-repository-intelligence");
    }
}
