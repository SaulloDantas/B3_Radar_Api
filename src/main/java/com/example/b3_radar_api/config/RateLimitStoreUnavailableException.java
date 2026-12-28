package com.example.b3_radar_api.config;

public class RateLimitStoreUnavailableException extends RuntimeException {

    public RateLimitStoreUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
