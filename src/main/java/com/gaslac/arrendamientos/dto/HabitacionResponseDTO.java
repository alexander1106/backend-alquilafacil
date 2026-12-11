package com.gaslac.arrendamientos.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HabitacionResponseDTO {

    private Long id;

    private Long propiedadId;

    private String propiedadNombre;

    private String ciudadNombre;

    private String numero;

    private String tipo;

    private Integer piso;

    private BigDecimal precioMensual;

    private BigDecimal garantia;

    private String estado;

    private String telefonoContacto;

    private String descripcion;

    /** URL de la foto de portada (la primera), o null si no hay fotos. */
    private String portada;

    private List<String> fotos;

    private List<String> servicios;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

}
