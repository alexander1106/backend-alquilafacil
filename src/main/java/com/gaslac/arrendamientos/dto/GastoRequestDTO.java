package com.gaslac.arrendamientos.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class GastoRequestDTO {

    private Long propiedadId;

    /** Opcional: LUZ, AGUA, INTERNET, LIMPIEZA, MANTENIMIENTO, IMPUESTOS u OTROS. Si se omite, OTROS al crear o no cambia al editar. */
    private String categoria;

    @NotBlank(message = "La descripción del gasto es obligatoria.")
    @Size(max = 200, message = "La descripción no puede superar los 200 caracteres.")
    private String descripcion;

    @NotNull(message = "El monto debe ser mayor a 0.")
    @Positive(message = "El monto debe ser mayor a 0.")
    private BigDecimal monto;

    @NotNull(message = "La fecha del gasto es obligatoria.")
    private LocalDate fecha;

}
