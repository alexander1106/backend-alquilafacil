package com.gaslac.arrendamientos.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.gaslac.arrendamientos.dto.ApiResponse;
import com.gaslac.arrendamientos.dto.GastoRequestDTO;
import com.gaslac.arrendamientos.service.GastosService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;


@RestController
@RequestMapping("/api/gastos")
@RequiredArgsConstructor
@Tag(name = "Gastos", description = "Endpoints para la gestión de gastos de las propiedades")
public class GastosController {


    private final GastosService service;



    /** Filtros opcionales: ?propiedadId= &categoria= */
    @GetMapping
    public ResponseEntity<ApiResponse<?>> listar(
            @RequestParam(required = false) Long propiedadId,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ){

        return Respuestas.lista("Listado de gastos.", service.listar(propiedadId, categoria, page, size));

    }



    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> obtener(
            @PathVariable Long id
    ){

        return Respuestas.de(200, "Gasto encontrado.", service.obtener(id));

    }



    @PostMapping
    public ResponseEntity<ApiResponse<?>> guardar(
            @Valid @RequestBody GastoRequestDTO request
    ){

        return Respuestas.de(201, "Gasto registrado correctamente.", service.guardar(request));

    }



    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody GastoRequestDTO request
    ){

        return Respuestas.de(200, "Gasto actualizado correctamente.", service.actualizar(id, request));

    }



    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> eliminar(
            @PathVariable Long id
    ){

        service.eliminar(id);

        return Respuestas.de(200, "Gasto eliminado correctamente.", null);

    }


}
