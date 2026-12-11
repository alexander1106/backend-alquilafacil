package com.gaslac.arrendamientos.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.gaslac.arrendamientos.dto.ApiResponse;
import com.gaslac.arrendamientos.dto.SoporteRequestDTO;
import com.gaslac.arrendamientos.dto.SoporteRespuestaDTO;
import com.gaslac.arrendamientos.service.SoporteService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;


@RestController
@RequestMapping("/api/soporte")
@RequiredArgsConstructor
@Tag(name = "Soporte", description = "Consultas de los propietarios a la plataforma")
public class SoporteController {


    private final SoporteService service;



    /** El propietario ve las suyas; el SUPERADMIN, todas. Filtro opcional: ?estado= */
    @GetMapping
    public ResponseEntity<ApiResponse<?>> listar(
            @RequestParam(required = false) String estado
    ){

        return Respuestas.de(200, "Listado de tickets de soporte.", service.listar(estado));

    }



    /** Solo propietarios. */
    @PostMapping
    public ResponseEntity<ApiResponse<?>> guardar(
            @Valid @RequestBody SoporteRequestDTO request
    ){

        return Respuestas.de(201, "Tu consulta fue enviada. Te responderemos pronto.", service.guardar(request));

    }



    /** Solo SUPERADMIN: responde y/o cambia el estado. */
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> responder(
            @PathVariable Long id,
            @RequestBody SoporteRespuestaDTO request
    ){

        return Respuestas.de(200, "Ticket actualizado correctamente.", service.responder(id, request));

    }


}
