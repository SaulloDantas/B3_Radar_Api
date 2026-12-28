package com.example.b3_radar_api.exception;

import org.springframework.http.HttpStatus;

public class BrapiException extends RuntimeException {

    private final HttpStatus status;

    public BrapiException(HttpStatus status, String mensagem, Throwable causa) {
        super(mensagem, causa);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
