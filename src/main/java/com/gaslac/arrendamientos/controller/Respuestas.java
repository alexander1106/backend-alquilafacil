package com.gaslac.arrendamientos.controller;

import java.time.LocalDateTime;

import org.springframework.http.ResponseEntity;

import com.gaslac.arrendamientos.dto.ApiResponse;
import com.gaslac.arrendamientos.dto.Listado;

/** Arma las respuestas exitosas: el código HTTP y el sobre ApiResponse son asunto de esta capa. */
final class Respuestas {

    private Respuestas() {
    }

    static ResponseEntity<ApiResponse<?>> de(int status, String mensaje, Object data) {

        return ResponseEntity.status(status).body(
                ApiResponse.<Object>builder()
                        .success(true)
                        .status(status)
                        .message(mensaje)
                        .data(data)
                        .timestamp(LocalDateTime.now())
                        .build());

    }

    static ResponseEntity<ApiResponse<?>> lista(String mensaje, Listado<?> listado) {

        return ResponseEntity.ok(
                ApiResponse.<Object>builder()
                        .success(true)
                        .status(200)
                        .message(mensaje)
                        .data(listado.items())
                        .pagina(listado.pagina())
                        .timestamp(LocalDateTime.now())
                        .build());

    }
}
