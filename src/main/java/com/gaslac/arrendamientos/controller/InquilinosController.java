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
import com.gaslac.arrendamientos.dto.InquilinoRequestDTO;
import com.gaslac.arrendamientos.dto.InquilinoRetiroDTO;
import com.gaslac.arrendamientos.service.InquilinosService;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;


@RestController
@RequestMapping("/api/inquilinos")
@RequiredArgsConstructor
@Tag(name = "Inquilinos", description = "Endpoints para la gestión de inquilinos")
public class InquilinosController {


    private final InquilinosService service;



    /** Lista inquilinos; filtros opcionales: ?propiedadId=&habitacionId=&estado=ACTIVO|RETIRADO */
    @GetMapping
    public ResponseEntity<ApiResponse<?>> listar(
            @RequestParam(required = false) Long propiedadId,
            @RequestParam(required = false) Long habitacionId,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ){

        return Respuestas.lista("Listado de inquilinos.", service.listar(propiedadId, habitacionId, estado, page, size));

    }



    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> obtener(
            @PathVariable Long id
    ){

        return Respuestas.de(200, "Inquilino encontrado.", service.obtener(id));

    }



    @PostMapping
    public ResponseEntity<ApiResponse<?>> guardar(
            @RequestBody InquilinoRequestDTO request
    ){

        return Respuestas.de(201, request.getContrato() != null ? "Inquilino registrado y contrato generado correctamente." : "Inquilino registrado correctamente.", service.guardar(request));

    }



    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> actualizar(
            @PathVariable Long id,
            @RequestBody InquilinoRequestDTO request
    ){

        return Respuestas.de(200, "Inquilino actualizado correctamente.", service.actualizar(id, request));

    }



    /** Retira al inquilino y libera su habitación. El body es opcional. */
    @PostMapping("/{id}/retirar")
    public ResponseEntity<ApiResponse<?>> retirar(
            @PathVariable Long id,
            @RequestBody(required = false) InquilinoRetiroDTO request
    ){

        return Respuestas.de(200, "Inquilino retirado. La habitación quedó disponible.", service.retirar(id, request));

    }



    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> eliminar(
            @PathVariable Long id
    ){

        service.eliminar(id);

        return Respuestas.de(200, "Inquilino eliminado correctamente.", null);

    }


}
