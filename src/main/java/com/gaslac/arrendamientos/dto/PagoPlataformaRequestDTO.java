package com.gaslac.arrendamientos.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class PagoPlataformaRequestDTO {

    private Long propietarioId;

    /** Cualquier día del mes que se cobra; se guarda como el día 1. */
    @NotNull(message = "El mes a cobrar es obligatorio.")
    private LocalDate periodo;

    /** Opcional al crear: si se omite, el precio mensual del plan del propietario. */
    @Positive(message = "El monto debe ser mayor a 0.")
    private BigDecimal monto;

    /** Opcional. Si se omite, el día 5 del mes cobrado. */
    private LocalDate fechaVencimiento;

    /** Opcional: PENDIENTE o PAGADO. Al crear, si se omite, PENDIENTE. */
    private String estado;

    /** Opcional, solo con PAGADO. Si se omite, hoy. */
    private LocalDate fechaPago;

    /** Opcional, solo con PAGADO: EFECTIVO, TRANSFERENCIA, YAPE o PLIN. Si se omite, EFECTIVO. */
    private String metodo;

    /** Opcional. */
    private String notas;

}
