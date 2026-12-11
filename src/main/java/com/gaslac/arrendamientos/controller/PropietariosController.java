package com.gaslac.arrendamientos.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gaslac.arrendamientos.dto.ApiResponse;
import com.gaslac.arrendamientos.dto.PropietarioRequestDTO;
import com.gaslac.arrendamientos.service.PropietariosService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/propietarios")
@RequiredArgsConstructor
@Tag(name = "Propietarios", description = "Cuentas de propietarios (solo SUPERADMIN)")
public class PropietariosController {

    private final PropietariosService service;

    @GetMapping
    public ResponseEntity<ApiResponse<?>> listar() {
        return Respuestas.de(200, "Listado de propietarios.", service.listar());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> obtener(@PathVariable Long id) {
        return Respuestas.de(200, "Propietario encontrado.", service.obtener(id));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<?>> guardar(@Valid @RequestBody PropietarioRequestDTO request) {
        return Respuestas.de(201, "Propietario registrado correctamente.", service.guardar(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> actualizar(@PathVariable Long id, @Valid @RequestBody PropietarioRequestDTO request) {
        return Respuestas.de(200, "Propietario actualizado.", service.actualizar(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> eliminar(@PathVariable Long id) {
        service.eliminar(id);
        return Respuestas.de(200, "Propietario eliminado.", null);
    }
}
