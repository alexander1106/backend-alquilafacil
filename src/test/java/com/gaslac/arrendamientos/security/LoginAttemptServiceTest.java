package com.gaslac.arrendamientos.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LoginAttemptServiceTest {

    /** Reloj que avanza solo cuando el test lo pide. */
    private static final class RelojManual extends Clock {

        private Instant ahora = Instant.parse("2026-01-01T10:00:00Z");

        void avanzar(Duration d) {
            ahora = ahora.plus(d);
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return ahora;
        }
    }

    private RelojManual reloj;

    private LoginAttemptService servicio;

    @BeforeEach
    void preparar() {
        reloj = new RelojManual();
        servicio = new LoginAttemptService(reloj);
    }

    private void fallar(int veces, String ip, String usuario) {
        for (int i = 0; i < veces; i++) {
            servicio.registrarFallo(ip, usuario);
        }
    }

    @Test
    void conMenosDeCincoFallosNoBloquea() {

        fallar(4, "1.1.1.1", "ana");

        assertEquals(0, servicio.segundosBloqueado("1.1.1.1", "ana"));
    }

    @Test
    void alQuintoFalloBloqueaPorQuinceMinutos() {

        fallar(5, "1.1.1.1", "ana");

        assertEquals(15 * 60, servicio.segundosBloqueado("1.1.1.1", "ana"));
    }

    @Test
    void elBloqueoSeLevantaCuandoPasaElTiempo() {

        fallar(5, "1.1.1.1", "ana");
        reloj.avanzar(Duration.ofMinutes(10));

        assertEquals(5 * 60, servicio.segundosBloqueado("1.1.1.1", "ana"));

        reloj.avanzar(Duration.ofMinutes(5));

        assertEquals(0, servicio.segundosBloqueado("1.1.1.1", "ana"));
    }

    @Test
    void unExitoReiniciaElContador() {

        fallar(4, "1.1.1.1", "ana");
        servicio.registrarExito("1.1.1.1", "ana");
        fallar(4, "1.1.1.1", "ana");

        assertEquals(0, servicio.segundosBloqueado("1.1.1.1", "ana"));
    }

    @Test
    void cuentaPorIpYUsuarioPorSeparado() {

        fallar(5, "1.1.1.1", "ana");

        assertTrue(servicio.segundosBloqueado("1.1.1.1", "ana") > 0);
        assertEquals(0, servicio.segundosBloqueado("2.2.2.2", "ana"));
        assertEquals(0, servicio.segundosBloqueado("1.1.1.1", "luis"));
    }

    @Test
    void elUsuarioNoDistingueMayusculasNiEspaciosExtremos() {

        fallar(3, "1.1.1.1", "Ana");
        fallar(2, "1.1.1.1", "  ana ");

        assertTrue(servicio.segundosBloqueado("1.1.1.1", "ANA") > 0);
    }

    @Test
    void losFallosViejosNoSeAcumulanConLosNuevos() {

        fallar(4, "1.1.1.1", "ana");
        reloj.avanzar(Duration.ofMinutes(16));
        fallar(4, "1.1.1.1", "ana");

        assertEquals(0, servicio.segundosBloqueado("1.1.1.1", "ana"));
    }
}
