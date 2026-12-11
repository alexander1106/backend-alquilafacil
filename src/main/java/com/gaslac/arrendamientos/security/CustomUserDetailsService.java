package com.gaslac.arrendamientos.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.gaslac.arrendamientos.entity.Usuarios;
import com.gaslac.arrendamientos.repository.UsuariosRepository;

import lombok.RequiredArgsConstructor;

/**
 * Todas las cuentas viven en la tabla usuarios y el rol (SUPERADMIN o
 * ADMINISTRADOR) sale de la propia fila, así que el login hace una sola
 * búsqueda. Las cuentas con estadoCuenta = inactivo no pueden ingresar.
 */
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UsuariosRepository usuariosRepository;

    @Override
    public UserDetails loadUserByUsername(String usuario) {
        return usuariosRepository.findByUsuarioIgnoreCase(usuario)
                .map(this::toAuthenticatedUser)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario o contraseña incorrectos."));
    }

    private AuthenticatedUser toAuthenticatedUser(Usuarios u) {
        boolean activo = u.getEstadoCuenta() == Usuarios.EstadoCuenta.activo;
        return new AuthenticatedUser(
                u.getId(),
                u.getUsuario(),
                u.getPasswordHash(),
                u.getRol(),
                activo
        );
    }
}
