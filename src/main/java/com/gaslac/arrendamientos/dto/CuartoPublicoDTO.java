package com.gaslac.arrendamientos.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Ficha pública de una habitación para el catálogo de inquilinos (sin
 * sesión). No incluye datos del propietario (nombre, email, credenciales) ni
 * la dirección exacta de la propiedad: solo lo necesario para mostrar el
 * anuncio y contactar por WhatsApp.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CuartoPublicoDTO {

    private Long id;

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

    private String portada;

    private List<String> fotos;

    private List<String> servicios;

    private LocalDateTime createdAt;

}
