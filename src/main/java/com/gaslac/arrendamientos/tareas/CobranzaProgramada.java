package com.gaslac.arrendamientos.tareas;

import java.time.LocalDate;
import java.time.ZoneId;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import lombok.RequiredArgsConstructor;

/**
 * Dispara la cobranza todos los días y también al arrancar (por si la app estaba apagada a la hora
 * programada). Se apaga con app.tareas.enabled=false. Pensado para una sola instancia del backend.
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "app.tareas.enabled", havingValue = "true")
@RequiredArgsConstructor
public class CobranzaProgramada {

    private static final Logger log = LoggerFactory.getLogger(CobranzaProgramada.class);

    private static final ZoneId PERU = ZoneId.of("America/Lima");

    private final CobranzaService cobranza;

    @Scheduled(cron = "${app.tareas.cron}", zone = "America/Lima")
    @EventListener(ApplicationReadyEvent.class)
    public void ejecutar() {

        try {

            LocalDate hoy = LocalDate.now(PERU);
            int creados = cobranza.generarPagosDelMes(hoy);
            int avisos = cobranza.enviarRecordatorios(hoy);

            log.info("Cobranza automática: {} pagos generados, {} recordatorios enviados.", creados, avisos);

        } catch (RuntimeException e) {

            log.error("Falló la cobranza automática", e);

        }
    }
}
