package com.example.b3_radar_api.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI b3RadarOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("B3 Radar API")
                        .version("v1")
                        .description("API REST para consulta de cotações, histórico de preços, dividendos e listagem de ativos da B3, com cache Caffeine e rate limit por IP, integrada à brapi.dev.")
                        .license(new License().name("MIT")));
    }
}
