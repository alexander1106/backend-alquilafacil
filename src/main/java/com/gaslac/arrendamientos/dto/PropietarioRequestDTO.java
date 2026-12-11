package com.gaslac.arrendamientos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PropietarioRequestDTO {


    @NotBlank(message = "El nombre del propietario es obligatorio.")
    private String nombre;


    @NotBlank(message = "El usuario de ingreso es obligatorio.")
    private String usuario;


    @NotBlank(message = "El correo electrónico es obligatorio.")
    private String email;


    /** Obligatoria al crear; al editar es opcional (si se omite no cambia). */
    private String password;


    @NotBlank(message = "El teléfono es obligatorio.")
    private String telefono;


    @NotNull(message = "La ciudad es obligatoria.")
    private Long ciudadId;


    @NotNull(message = "El plan es obligatorio.")
    private Long planId;


    /** Opcional: "activo" o "inactivo". Si se omite, no cambia. */
    private String estadoCuenta;


    /** Opcional: "AL_DIA", "VENCIDO" o "EN_PRUEBA". Si se omite, no cambia. */
    private String estadoPagoPlan;


}
