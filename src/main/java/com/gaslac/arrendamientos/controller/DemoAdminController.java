package com.gaslac.arrendamientos.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gaslac.arrendamientos.dto.ApiResponse;
import com.gaslac.arrendamientos.service.DemoService;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;


@RestController
@RequestMapping("/api/demo")
@RequiredArgsConstructor
@Tag(name = "Demo", description = "Administración de la cuenta demo (solo SUPERADMIN)")
public class DemoAdminController {


    private final DemoService service;



    @GetMapping
    public ResponseEntity<ApiResponse<?>> estado(){

        return Respuestas.de(200, "Estado de la demo.", service.estado());

    }



    /** Borra los cambios de los visitantes y deja la demo con sus datos de ejemplo. */
    @PostMapping("/reiniciar")
    public ResponseEntity<ApiResponse<?>> reiniciar(){

        return Respuestas.de(200, "La demo se reinició con sus datos de ejemplo.", service.reiniciar());

    }


}
