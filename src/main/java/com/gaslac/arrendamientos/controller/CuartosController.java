package com.gaslac.arrendamientos.controller;

import java.math.BigDecimal;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.gaslac.arrendamientos.dto.ApiResponse;
import com.gaslac.arrendamientos.service.CuartosPublicosService;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

/**
 * Catálogo público de habitaciones disponibles: no requiere sesión (ver
 * SecurityConfig, GET /api/cuartos/** está en permitAll). Nunca expone
 * datos del propietario ni la dirección exacta de la propiedad.
 */
@RestController
@RequestMapping("/api/cuartos")
@RequiredArgsConstructor
@SecurityRequirements
@Tag(name = "Cuartos (catálogo público)", description = "Búsqueda pública de habitaciones disponibles, sin sesión")
public class CuartosController {


    private final CuartosPublicosService service;



    /**
     * Búsqueda con filtros. "soloDisponibles" es true por defecto (así se
     * ve el catálogo al entrar); pásalo en false para ver todos los estados.
     */
    @GetMapping
    public ResponseEntity<ApiResponse<?>> buscar(
            @RequestParam(required = false) Long ciudadId,
            @RequestParam(required = false) String tipo,
            @RequestParam(required = false) BigDecimal precioMax,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Boolean soloDisponibles
    ){

        var data = service.buscar(ciudadId, tipo, precioMax, q, soloDisponibles);

        return Respuestas.de(200, data.size() + " habitación(es) encontrada(s).", data);

    }



    /** Ciudades y tipos con su cantidad, y el rango de precios, para armar los filtros. */
    @GetMapping("/filtros")
    public ResponseEntity<ApiResponse<?>> filtros(){

        return Respuestas.de(200, "Filtros del catálogo.", service.filtros());

    }



    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> obtener(
            @PathVariable Long id
    ){

        return Respuestas.de(200, "Habitación encontrada.", service.obtener(id));

    }


}
