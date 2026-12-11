package com.gaslac.arrendamientos.dto;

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
public class InquilinoResponseDTO {

    private Long id;

    private String nombre;

    private String dni;

    private String telefono;

    private String email;

    private Long propiedadId;

    private String propiedadNombre;

    private Long habitacionId;

    private String habitacionNumero;

    private LocalDate fechaIngreso;

    private Integer diaPago;

    /** ACTIVO o RETIRADO. */
    private String estado;

    private LocalDate fechaSalida;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    /** El contrato ACTIVO del inquilino, si tiene uno. null si no se generó o ya no tiene. */
    private ContratoResponseDTO contratoActivo;

}
