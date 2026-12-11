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
public class MantenimientoResponseDTO {

    private Long id;

    private Long propiedadId;

    private String propiedadNombre;

    private Long habitacionId;

    private String habitacionNumero;

    private String problema;

    private String prioridad;

    private String estado;

    private String detalles;

    private LocalDateTime resueltoEn;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

}
