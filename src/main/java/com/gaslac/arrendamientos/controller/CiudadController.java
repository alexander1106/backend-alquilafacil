package com.gaslac.arrendamientos.controller;


import com.gaslac.arrendamientos.dto.ApiResponse;
import com.gaslac.arrendamientos.dto.CiudadRequestDTO;
import com.gaslac.arrendamientos.service.CiudadService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;



@RestController
@RequestMapping("/api/ciudades")
@RequiredArgsConstructor
@Tag (name = "Ciudades", description = "Endpoints para la gestión de ciudades")
public class CiudadController {



    private final CiudadService service;



    @GetMapping
    public ResponseEntity<ApiResponse<?>> listar(){

        return Respuestas.de(200, "Listado de ciudades.", service.listar());

    }




    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> obtener(
            @PathVariable Long id
    ){

        return Respuestas.de(200, "Ciudad encontrada.", service.obtener(id));

    }




    @PostMapping
    public ResponseEntity<ApiResponse<?>> guardar(
            @Valid @RequestBody CiudadRequestDTO ciudad
    ){

        return Respuestas.de(201, "Ciudad registrada correctamente.", service.guardar(ciudad));

    }





    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody CiudadRequestDTO ciudad
    ){

        return Respuestas.de(200, "Ciudad actualizada correctamente.", service.actualizar(id, ciudad));

    }






    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> eliminar(
            @PathVariable Long id
    ){

        service.eliminar(id);

        return Respuestas.de(200, "Ciudad eliminada correctamente.", null);

    }


}