package com.gaslac.arrendamientos.dto;

import java.math.BigDecimal;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Datos para armar los filtros del catálogo público (chips de ciudad, tipos, rango de precio). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CuartosFiltrosDTO {

    private List<CiudadConteoDTO> ciudades;

    private List<TipoConteoDTO> tipos;

    private BigDecimal precioMinimo;

    private BigDecimal precioMaximo;

    private long total;

}
