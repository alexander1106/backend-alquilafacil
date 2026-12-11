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
public class GastoResponseDTO {

    private Long id;

    private Long propiedadId;

    private String propiedadNombre;

    private String categoria;

    private String descripcion;

    private BigDecimal monto;

    private LocalDate fecha;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

}
