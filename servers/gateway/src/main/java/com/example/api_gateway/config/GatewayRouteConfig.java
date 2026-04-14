package com.example.api_gateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayRouteConfig {

    @Bean
    public RouteLocator customRoutes(RouteLocatorBuilder builder) {
        return builder.routes()
                // Model type API -> model-type-service
                .route("model-type-api", r -> r
                    .path("/api/models/types", "/api/models/types/**")
                    .uri("lb://model-type-service"))

                // Architecture API -> architecture-service
                .route("architecture-api", r -> r
                    .path("/api/model-architectures/**")
                    .uri("lb://architecture-service"))

                // Tất cả REST API hiện tại đang expose ở core-management-service
                .route("core-api", r -> r
                    .path("/api/**")
                    .uri("lb://core-management-service"))

                // Endpoint realtime training trực tiếp từ ai-spring-service
                .route("ai-train", r -> r
                    .path("/train/**")
                    .uri("lb://ai-spring-service"))
                
                .build();
    }
}
