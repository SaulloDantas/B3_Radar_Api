package com.example.b3_radar_api.exception;

public class CotacaoNaoEncontradaException extends RuntimeException {

    public CotacaoNaoEncontradaException(String symbols) {
        super("Cotação não encontrada para: " + symbols);
    }
}
