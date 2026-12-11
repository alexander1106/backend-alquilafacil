package com.gaslac.arrendamientos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class MantenimientoRequestDTO {

    private Long propiedadId;

    private Long habitacionId;

    @NotBlank(message = "El problema o avería es obligatorio.")
    @Size(max = 200, message = "El problema no puede superar los 200 caracteres.")
    private String problema;

    /** Opcional: BAJA, MEDIA, ALTA o URGENTE. Si se omite, MEDIA al crear o no cambia al editar. */
    private String prioridad;

    /** Opcional. */
    @Size(max = 1000, message = "Los detalles no pueden superar los 1000 caracteres.")
    private String detalles;

    /**
     * Solo se usa al editar. Opcional: ABIERTO, EN_PROCESO, RESUELTO o
     * CANCELADO. Al crear siempre queda en ABIERTO.
     */
    private String estado;

}
