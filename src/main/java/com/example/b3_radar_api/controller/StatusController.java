package com.example.b3_radar_api.controller;

import com.example.b3_radar_api.dto.StatusResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/status")
@Tag(name = "Status", description = "Verificação de disponibilidade da API")
public class StatusController {

    private final String applicationName;

    public StatusController(@Value("${spring.application.name:b3-radar-api}") String applicationName) {
        this.applicationName = applicationName;
    }

    @Operation(summary = "Verificar status da API", description = "Endpoint de health check público. Não exige API key nem é afetado pelo rate limit.", security = {})
    @GetMapping
    public StatusResponse status() {
        return new StatusResponse("UP", applicationName, Instant.now());
    }
}
