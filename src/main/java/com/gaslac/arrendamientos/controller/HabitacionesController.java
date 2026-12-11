package com.gaslac.arrendamientos.controller;

import org.springframework.http.MediaType;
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
import org.springframework.web.multipart.MultipartFile;

import com.gaslac.arrendamientos.dto.ApiResponse;
import com.gaslac.arrendamientos.dto.HabitacionRequestDTO;
import com.gaslac.arrendamientos.service.HabitacionesService;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;


@RestController
@RequestMapping("/api/habitaciones")
@RequiredArgsConstructor
@Tag(name = "Habitaciones", description = "Endpoints para la gestión de habitaciones")
public class HabitacionesController {


    private final HabitacionesService service;



    /** Lista las habitaciones; opcionalmente filtradas por propiedad (?propiedadId=). */
    @GetMapping
    public ResponseEntity<ApiResponse<?>> listar(
            @RequestParam(required = false) Long propiedadId
    ){

        return Respuestas.de(200, "Listado de habitaciones.", service.listar(propiedadId));

    }



    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> obtener(
            @PathVariable Long id
    ){

        return Respuestas.de(200, "Habitación encontrada.", service.obtener(id));

    }



    @PostMapping
    public ResponseEntity<ApiResponse<?>> guardar(
            @RequestBody HabitacionRequestDTO request
    ){

        return Respuestas.de(201, "Habitación registrada correctamente.", service.guardar(request));

    }



    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> actualizar(
            @PathVariable Long id,
            @RequestBody HabitacionRequestDTO request
    ){

        return Respuestas.de(200, "Habitación actualizada correctamente.", service.actualizar(id, request));

    }



    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> eliminar(
            @PathVariable Long id
    ){

        service.eliminar(id);

        return Respuestas.de(200, "Habitación eliminada correctamente.", null);

    }



    /**
     * Sube una foto (multipart, campo "archivo") y devuelve su URL. Esa URL se
     * incluye luego en la lista "fotos" al crear o editar la habitación.
     */
    @PostMapping(value = "/fotos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<?>> subirFoto(
            @RequestParam("archivo") MultipartFile archivo
    ){

        return Respuestas.de(201, "Foto subida correctamente.", service.subirFoto(archivo));

    }


}
