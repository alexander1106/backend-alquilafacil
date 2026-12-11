package com.gaslac.arrendamientos.controller;
import com.gaslac.arrendamientos.dto.ApiResponse;
import com.gaslac.arrendamientos.dto.PlanRequestDTO;
import com.gaslac.arrendamientos.service.PlanesService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/planes")
@RequiredArgsConstructor
@Tag (name = "Planes", description = "Endpoints para la gestión de planes")
public class PlanesController {
    private final PlanesService service;

    @GetMapping
    public ResponseEntity<ApiResponse<?>> listar(){
        return Respuestas.de(200, "Listado de planes.", service.listar());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> obtener(
            @PathVariable Long id){
        return Respuestas.de(200, "Plan encontrado.", service.obtener(id));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<?>> guardar(
            @Valid @RequestBody PlanRequestDTO plan){
        return Respuestas.de(201, "Plan registrado correctamente.", service.guardar(plan));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody PlanRequestDTO plan){
        return Respuestas.de(200, "Plan actualizado correctamente.", service.actualizar(id, plan));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> eliminar(
            @PathVariable Long id){
        service.eliminar(id);

        return Respuestas.de(200, "Plan eliminado correctamente.", null);
    }
}