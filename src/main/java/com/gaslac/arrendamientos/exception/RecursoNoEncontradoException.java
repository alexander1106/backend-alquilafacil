package com.gaslac.arrendamientos.exception;

import org.springframework.http.HttpStatus;

/** El recurso no existe o no pertenece a quien lo pide (404). */
public class RecursoNoEncontradoException extends ApiException {

    public RecursoNoEncontradoException(String mensaje) {
        super(HttpStatus.NOT_FOUND, mensaje);
    }
}
