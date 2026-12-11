package com.gaslac.arrendamientos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Consulta nueva de un propietario. */
@Data
public class SoporteRequestDTO {

    @NotBlank(message = "El asunto es obligatorio.")
    @Size(max = 200, message = "El asunto no puede superar los 200 caracteres.")
    private String asunto;

    @NotBlank(message = "El mensaje es obligatorio.")
    @Size(max = 2000, message = "El mensaje no puede superar los 2000 caracteres.")
    private String mensaje;

    /** Opcional: BAJA, MEDIA o ALTA. Si se omite, MEDIA. */
    private String prioridad;

}
