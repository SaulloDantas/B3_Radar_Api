package com.example.b3_radar_api.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String API_KEY_SCHEME = "ApiKeyAuth";

    @Bean
    OpenAPI b3RadarOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("B3 Radar API")
                        .version("v1")
                        .description("API REST para consulta de cotações, histórico de preços, dividendos e listagem de ativos da B3, com cache Caffeine, autenticação por API key e rate limit distribuído via Redis, integrada à brapi.dev.")
                        .license(new License().name("MIT")))
                .components(new Components().addSecuritySchemes(API_KEY_SCHEME, new SecurityScheme()
                        .type(SecurityScheme.Type.APIKEY)
                        .in(SecurityScheme.In.HEADER)
                        .name("X-API-Key")
                        .description("Chave de acesso configurada em API_KEYS (também aceita via Authorization: Bearer <key>).")))
                .addSecurityItem(new SecurityRequirement().addList(API_KEY_SCHEME));
    }
}
