package com.gaslac.arrendamientos.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContratoResponseDTO {

    private Long id;

    private Long inquilinoId;

    private String inquilinoNombre;

    private Long habitacionId;

    private String habitacionNumero;

    private Long propiedadId;

    private String propiedadNombre;

    private String plazo;

    private LocalDate fechaInicio;

    private LocalDate fechaFin;

    private BigDecimal rentaMensual;

    private BigDecimal depositoGarantia;

    private Boolean clausulaAllanamientoFuturo;

    private Boolean clausulaServiciosBasicos;

    private Boolean clausulaProhibicionSubarriendo;

    private Boolean clausulaNormasConvivencia;

    private String condicionesAdicionales;

    /** ACTIVO, FINALIZADO o RESCINDIDO. */
    private String estado;

    private LocalDate fechaFinalizacion;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

}
