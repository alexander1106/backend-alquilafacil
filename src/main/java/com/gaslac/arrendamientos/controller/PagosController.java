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
import com.gaslac.arrendamientos.dto.PagoRequestDTO;
import com.gaslac.arrendamientos.service.PagosService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;


@RestController
@RequestMapping("/api/pagos")
@RequiredArgsConstructor
@Tag(name = "Pagos", description = "Endpoints para la gestión de pagos de renta")
public class PagosController {


    private final PagosService service;



    /** Filtros opcionales: ?propiedadId= &inquilinoId= &estado= */
    @GetMapping
    public ResponseEntity<ApiResponse<?>> listar(
            @RequestParam(required = false) Long propiedadId,
            @RequestParam(required = false) Long inquilinoId,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ){

        return Respuestas.lista("Listado de pagos.", service.listar(propiedadId, inquilinoId, estado, page, size));

    }



    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> obtener(
            @PathVariable Long id
    ){

        return Respuestas.de(200, "Pago encontrado.", service.obtener(id));

    }



    @PostMapping
    public ResponseEntity<ApiResponse<?>> guardar(
            @Valid @RequestBody PagoRequestDTO request
    ){

        return Respuestas.de(201, "Pago registrado correctamente.", service.guardar(request));

    }



    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody PagoRequestDTO request
    ){

        return Respuestas.de(200, "Pago actualizado correctamente.", service.actualizar(id, request));

    }



    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> eliminar(
            @PathVariable Long id
    ){

        service.eliminar(id);

        return Respuestas.de(200, "Pago eliminado correctamente.", null);

    }


}
