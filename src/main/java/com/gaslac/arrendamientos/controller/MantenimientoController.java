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
import com.gaslac.arrendamientos.dto.MantenimientoRequestDTO;
import com.gaslac.arrendamientos.service.MantenimientoService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;


@RestController
@RequestMapping("/api/mantenimiento")
@RequiredArgsConstructor
@Tag(name = "Mantenimiento", description = "Endpoints para la gestión de tickets de mantenimiento")
public class MantenimientoController {


    private final MantenimientoService service;



    /** Filtros opcionales: ?propiedadId= &habitacionId= &estado= &prioridad= */
    @GetMapping
    public ResponseEntity<ApiResponse<?>> listar(
            @RequestParam(required = false) Long propiedadId,
            @RequestParam(required = false) Long habitacionId,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) String prioridad,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ){

        return Respuestas.lista("Listado de tickets de mantenimiento.", service.listar(propiedadId, habitacionId, estado, prioridad, page, size));

    }



    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> obtener(
            @PathVariable Long id
    ){

        return Respuestas.de(200, "Ticket encontrado.", service.obtener(id));

    }



    @PostMapping
    public ResponseEntity<ApiResponse<?>> guardar(
            @Valid @RequestBody MantenimientoRequestDTO request
    ){

        return Respuestas.de(201, "Ticket de mantenimiento registrado correctamente.", service.guardar(request));

    }



    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody MantenimientoRequestDTO request
    ){

        return Respuestas.de(200, "Ticket actualizado correctamente.", service.actualizar(id, request));

    }



    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> eliminar(
            @PathVariable Long id
    ){

        service.eliminar(id);

        return Respuestas.de(200, "Ticket eliminado correctamente.", null);

    }


}
