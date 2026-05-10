package com.prabhstein.airepo;

import com.prabhstein.airepo.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.scheduling.annotation.EnableAsync;

@EnableAsync
@EnableRetry
@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class AiRepositoryIntelligenceApplication {
    public static void main(String[] args) {
        SpringApplication.run(AiRepositoryIntelligenceApplication.class, args);
    }
}
