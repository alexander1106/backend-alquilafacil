package com.gaslac.arrendamientos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Lo que un cliente puede enviar al crear o editar una ciudad (id y fechas no). */
@Data
public class CiudadRequestDTO {

    @Size(max = 100, message = "El nombre no puede superar los 100 caracteres.")
    private String nombre;

    @NotBlank(message = "El departamento o región es obligatorio.")
    @Size(max = 100, message = "El departamento no puede superar los 100 caracteres.")
    private String departamento;

    @Size(max = 250, message = "Las notas no pueden superar los 250 caracteres.")
    private String notas;

    private Boolean activo;

    private Boolean destacado;

}
