package com.gaslac.arrendamientos.security;

/**
 * No hay un usuario autenticado en el contexto de seguridad. Es un tipo propio
 * (y no un IllegalStateException cualquiera) para que solo este caso se
 * traduzca a 401: el frontend cierra la sesión con cualquier 401, así que un
 * error ajeno no debe confundirse con una sesión vencida.
 */
public class SesionInvalidaException extends IllegalStateException {

    public SesionInvalidaException(String mensaje) {
        super(mensaje);
    }

}
