package com.prabhstein.airepo.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class OpenApiConfig {
    @Bean
    OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("AI Repository Intelligence API")
                        .version("0.1.0")
                        .description("Repository cloning, indexing, semantic search, grounded Q&A, and Spring architecture analysis."));
    }
}
