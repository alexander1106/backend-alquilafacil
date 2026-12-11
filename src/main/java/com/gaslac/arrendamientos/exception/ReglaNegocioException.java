package com.gaslac.arrendamientos.exception;

import org.springframework.http.HttpStatus;

/** Los datos no cumplen una regla del negocio (400). */
public class ReglaNegocioException extends ApiException {

    public ReglaNegocioException(String mensaje) {
        super(HttpStatus.BAD_REQUEST, mensaje);
    }
}
