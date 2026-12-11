package com.gaslac.arrendamientos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class PropiedadRequestDTO {

    @NotBlank(message = "El nombre es obligatorio.")
    private String nombre;

    @NotBlank(message = "La dirección es obligatoria.")
    private String direccion;

    @NotNull(message = "La ciudad es obligatoria.")
    private Long ciudadId;

    private Long propietarioId;

    @NotNull(message = "El número de pisos debe ser mayor a 0.")
    @Positive(message = "El número de pisos debe ser mayor a 0.")
    private Integer numeroPisos;
}