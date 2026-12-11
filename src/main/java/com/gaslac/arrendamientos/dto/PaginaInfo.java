package com.gaslac.arrendamientos.dto;

/** Datos de la página devuelta; solo viaja cuando el cliente pide paginar. */
public record PaginaInfo(int page, int size, long totalElementos, int totalPaginas) {
}
