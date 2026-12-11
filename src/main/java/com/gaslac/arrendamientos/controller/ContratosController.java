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
import com.gaslac.arrendamientos.dto.ContratoRequestDTO;
import com.gaslac.arrendamientos.service.ContratosService;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;


@RestController
@RequestMapping("/api/contratos")
@RequiredArgsConstructor
@Tag(name = "Contratos", description = "Endpoints para la gestión de contratos de arrendamiento")
public class ContratosController {


    private final ContratosService service;



    /** Filtros opcionales: ?inquilinoId= &habitacionId= &propiedadId= &estado= */
    @GetMapping
    public ResponseEntity<ApiResponse<?>> listar(
            @RequestParam(required = false) Long inquilinoId,
            @RequestParam(required = false) Long habitacionId,
            @RequestParam(required = false) Long propiedadId,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ){

        return Respuestas.lista("Listado de contratos.", service.listar(inquilinoId, habitacionId, propiedadId, estado, page, size));

    }



    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> obtener(
            @PathVariable Long id
    ){

        return Respuestas.de(200, "Contrato encontrado.", service.obtener(id));

    }



    /** Crea un contrato suelto para un inquilino que ya existe (ej. una renovación). */
    @PostMapping
    public ResponseEntity<ApiResponse<?>> guardar(
            @RequestBody ContratoRequestDTO request
    ){

        return Respuestas.de(201, "Contrato registrado correctamente.", service.guardar(request));

    }



    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> actualizar(
            @PathVariable Long id,
            @RequestBody ContratoRequestDTO request
    ){

        return Respuestas.de(200, "Contrato actualizado correctamente.", service.actualizar(id, request));

    }



    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> eliminar(
            @PathVariable Long id
    ){

        service.eliminar(id);

        return Respuestas.de(200, "Contrato eliminado correctamente.", null);

    }


}
