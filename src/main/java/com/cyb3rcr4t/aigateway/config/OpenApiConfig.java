package com.cyb3rcr4t.aigateway.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI gatewayOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Java AI Eval Gateway API")
                        .version("0.3.0")
                        .description("Spring Boot 3.4 AI/RAG microservice with hybrid retrieval, Resilience4j LLM fault tolerance, deterministic response validation, Prometheus telemetry, and golden evaluation endpoints."));
    }
}
