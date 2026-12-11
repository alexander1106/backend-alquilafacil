package com.gaslac.arrendamientos.dto;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SoporteResponseDTO {

    private Long id;

    private Long propietarioId;

    private String propietarioNombre;

    private String asunto;

    private String mensaje;

    /** BAJA, MEDIA o ALTA. */
    private String prioridad;

    /** ABIERTO o RESUELTO. */
    private String estado;

    private String respuesta;

    private LocalDateTime respondidoEn;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

}
