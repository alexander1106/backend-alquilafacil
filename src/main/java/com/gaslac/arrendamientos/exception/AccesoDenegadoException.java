package com.gaslac.arrendamientos.exception;

import org.springframework.http.HttpStatus;

/** La cuenta no puede hacer esta operación (403). */
public class AccesoDenegadoException extends ApiException {

    public AccesoDenegadoException(String mensaje) {
        super(HttpStatus.FORBIDDEN, mensaje);
    }
}
