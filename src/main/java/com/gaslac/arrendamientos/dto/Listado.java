package com.gaslac.arrendamientos.dto;

import java.util.List;

/** Resultado de un listado: los elementos y, si se paginó, la información de la página. */
public record Listado<T>(List<T> items, PaginaInfo pagina) {
}
