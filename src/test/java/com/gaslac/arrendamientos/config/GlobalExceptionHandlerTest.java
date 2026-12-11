package com.gaslac.arrendamientos.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import com.gaslac.arrendamientos.dto.ApiResponse;
import com.gaslac.arrendamientos.security.SesionInvalidaException;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void soloLaSesionInvalidaDa401() {

        ResponseEntity<ApiResponse<Void>> res = handler.sesionInvalida(new SesionInvalidaException("sin usuario"));

        assertEquals(401, res.getStatusCode().value());
        assertFalse(res.getBody().isSuccess());
    }

    /** Un IllegalStateException cualquiera NO debe ser 401: el frontend cerraría la sesión del usuario. */
    @Test
    void unErrorInesperadoDa500ConMensajeGenericoYSinFiltrarElDetalle() {

        ResponseEntity<ApiResponse<Void>> res = handler.inesperado(new IllegalStateException("detalle-interno-secreto"));

        assertEquals(500, res.getStatusCode().value());
        assertFalse(res.getBody().getMessage().contains("detalle-interno-secreto"));
        assertFalse(res.getBody().isSuccess());
        assertEquals(500, res.getBody().getStatus());
    }

    @Test
    void unArchivoDemasiadoGrandeDa413() {

        ResponseEntity<ApiResponse<Void>> res = handler.archivoGrande(new MaxUploadSizeExceededException(5));

        assertEquals(413, res.getStatusCode().value());
    }
}
