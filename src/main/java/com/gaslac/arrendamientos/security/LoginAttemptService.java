package com.gaslac.arrendamientos.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

/**
 * Freno a la fuerza bruta en el login: tras {@link #MAX_INTENTOS} fallos
 * seguidos de la misma combinación IP + usuario se bloquea por
 * {@link #BLOQUEO}. Un login correcto lo reinicia.
 *
 * Es en memoria: sirve para una sola instancia del backend (con varias, cada
 * una cuenta por separado). Si la app va detrás de un proxy, hay que activar
 * server.forward-headers-strategy para que la IP sea la del cliente.
 */
@Component
public class LoginAttemptService {

    static final int MAX_INTENTOS = 5;

    static final Duration BLOQUEO = Duration.ofMinutes(15);

    /** Tope de combinaciones recordadas, para que un atacante no llene la memoria. */
    static final int MAX_CLAVES = 10_000;

    private record Intento(int fallos, Instant primerFallo, Instant bloqueadoHasta) {}

    private final Map<String, Intento> intentos = new ConcurrentHashMap<>();

    private final Clock clock;

    public LoginAttemptService() {
        this(Clock.systemUTC());
    }

    LoginAttemptService(Clock clock) {
        this.clock = clock;
    }

    /** Segundos que faltan para poder intentar de nuevo; 0 si no está bloqueado. */
    public long segundosBloqueado(String ip, String usuario) {

        Intento intento = intentos.get(clave(ip, usuario));

        if (intento == null || intento.bloqueadoHasta() == null) {
            return 0;
        }

        long restante = Duration.between(clock.instant(), intento.bloqueadoHasta()).toSeconds();

        return Math.max(0, restante);
    }

    public void registrarFallo(String ip, String usuario) {

        Instant ahora = clock.instant();

        if (intentos.size() >= MAX_CLAVES) {
            limpiarVencidos(ahora);
        }

        intentos.compute(clave(ip, usuario), (k, actual) -> {

            // Si ya pasó la ventana del primer fallo, se empieza de cero.
            if (actual == null || ahora.isAfter(actual.primerFallo().plus(BLOQUEO))) {
                return new Intento(1, ahora, null);
            }

            int fallos = actual.fallos() + 1;

            return new Intento(
                    fallos,
                    actual.primerFallo(),
                    fallos >= MAX_INTENTOS ? ahora.plus(BLOQUEO) : actual.bloqueadoHasta()
            );
        });
    }

    public void registrarExito(String ip, String usuario) {
        intentos.remove(clave(ip, usuario));
    }

    private void limpiarVencidos(Instant ahora) {
        intentos.entrySet().removeIf(e -> ahora.isAfter(e.getValue().primerFallo().plus(BLOQUEO)));
    }

    private static String clave(String ip, String usuario) {
        return ip + "|" + (usuario == null ? "" : usuario.trim().toLowerCase());
    }
}
