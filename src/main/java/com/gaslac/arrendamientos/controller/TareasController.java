package com.gaslac.arrendamientos.controller;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gaslac.arrendamientos.dto.ApiResponse;
import com.gaslac.arrendamientos.tareas.CobranzaService;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/tareas")
@RequiredArgsConstructor
@Tag(name = "Tareas", description = "Ejecución manual de las tareas automáticas (solo SUPERADMIN)")
public class TareasController {

    private final CobranzaService cobranza;

    @PostMapping("/cobranza")
    public ResponseEntity<ApiResponse<?>> cobranza() {

        LocalDate hoy = LocalDate.now(ZoneId.of("America/Lima"));
        int creados = cobranza.generarPagosDelMes(hoy);
        int avisos = cobranza.enviarRecordatorios(hoy);

        return Respuestas.de(200, "Cobranza ejecutada.",
                Map.of("pagosGenerados", creados, "recordatoriosEnviados", avisos));
    }
}
