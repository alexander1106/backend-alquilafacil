package com.gaslac.arrendamientos.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static AuthenticatedUser getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser user)) {
            throw new SesionInvalidaException("No hay un usuario autenticado en el contexto de seguridad.");
        }

        return user;
    }

    public static boolean isSuperAdmin() {
        return getCurrentUser().getRol() == Rol.SUPERADMIN;
    }
}
