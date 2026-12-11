package com.gaslac.arrendamientos.exception;

import org.springframework.http.HttpStatus;

/** La operación choca con datos existentes (409). */
public class ConflictoException extends ApiException {

    public ConflictoException(String mensaje) {
        super(HttpStatus.CONFLICT, mensaje);
    }
}
