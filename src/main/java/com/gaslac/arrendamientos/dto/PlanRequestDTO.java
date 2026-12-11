package com.gaslac.arrendamientos.dto;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

/** Lo que un cliente puede enviar al crear o editar un plan (id y fechas no). */
@Data
public class PlanRequestDTO {

    @NotBlank(message = "El nombre del plan es obligatorio.")
    private String nombre;

    @NotNull(message = "El precio mensual es obligatorio y no puede ser negativo (usa 0 para un plan gratuito).")
    @PositiveOrZero(message = "El precio mensual es obligatorio y no puede ser negativo (usa 0 para un plan gratuito).")
    private BigDecimal precioMensual;

    @NotNull(message = "El límite de habitaciones debe ser mayor a cero (usa 999 para ilimitadas).")
    @Positive(message = "El límite de habitaciones debe ser mayor a cero (usa 999 para ilimitadas).")
    private Integer cuartosLimite;

    /** Obligatorio al crear; al editar, si se omite no cambia. */
    @Positive(message = "El límite de propiedades debe ser mayor a cero (usa 999 para ilimitadas).")
    private Integer propiedadesLimite;

    private String descripcion;

    private Boolean destacado;

    private List<String> beneficios;

    private Boolean activo;

}
