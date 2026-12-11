package com.gaslac.arrendamientos.exception;

import org.springframework.http.HttpStatus;

/**
 * Error de negocio con su código HTTP. Los services lanzan una de sus subclases y
 * GlobalExceptionHandler la convierte en un ApiResponse. Al ser RuntimeException, además
 * revierte la transacción en curso.
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String mensaje) {
        super(mensaje);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
