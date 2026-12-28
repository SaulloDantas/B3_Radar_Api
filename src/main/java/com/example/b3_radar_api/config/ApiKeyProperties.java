package com.example.b3_radar_api.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

@ConfigurationProperties(prefix = "app.api-key")
public record ApiKeyProperties(
        boolean enabled,
        List<String> keys,
        String headerName,
        boolean acceptBearer) {

    public ApiKeyProperties {
        keys = keys == null
                ? List.of()
                : keys.stream().map(String::trim).filter(StringUtils::hasText).toList();
        headerName = StringUtils.hasText(headerName) ? headerName.trim() : "X-API-Key";
    }
}
