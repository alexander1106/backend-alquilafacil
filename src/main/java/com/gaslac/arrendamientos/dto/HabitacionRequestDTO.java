package com.gaslac.arrendamientos.dto;

import java.math.BigDecimal;
import java.util.List;

import lombok.Data;

@Data
public class HabitacionRequestDTO {

    private Long propiedadId;

    private String numero;

    private String tipo;

    private Integer piso;

    private BigDecimal precioMensual;

    /** Opcional. */
    private BigDecimal garantia;

    /** Opcional: DISPONIBLE, OCUPADA, RESERVADA o MANTENIMIENTO. */
    private String estado;

    /** Opcional. */
    private String telefonoContacto;

    /** Opcional. */
    private String descripcion;

    /** Opcional. URLs en orden; la primera es la portada. Si se omite, no cambia. */
    private List<String> fotos;

    /** Opcional. Si se omite, no cambia. */
    private List<String> servicios;

}
