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
public class PagoResponseDTO {

    private Long id;

    private Long inquilinoId;

    private String inquilinoNombre;

    private Long habitacionId;

    private String habitacionNumero;

    private Long propiedadId;

    private String propiedadNombre;

    private LocalDate periodo;

    private BigDecimal monto;

    private LocalDate fechaVencimiento;

    private LocalDate fechaPago;

    /** EFECTIVO, TRANSFERENCIA, YAPE o PLIN; null mientras no esté pagado. */
    private String metodo;

    /** PENDIENTE o PAGADO. */
    private String estado;

    /** true si está PENDIENTE y ya pasó la fecha de vencimiento. */
    private boolean vencido;

    private String notas;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

}
