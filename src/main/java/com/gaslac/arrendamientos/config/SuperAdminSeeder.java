package com.gaslac.arrendamientos.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.gaslac.arrendamientos.entity.Usuarios;
import com.gaslac.arrendamientos.repository.UsuariosRepository;
import com.gaslac.arrendamientos.security.Rol;

import lombok.RequiredArgsConstructor;

/**
 * Crea el primer SUPERADMIN al arrancar la app si la tabla "usuarios"
 * está vacía. A partir de ahí, ese SUPERADMIN es quien crea las cuentas
 * de administrador (propietarios, rol ADMINISTRADOR en la misma tabla
 * usuarios) desde /api/propietarios.
 */
@Component
@Order(1)
@RequiredArgsConstructor
public class SuperAdminSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SuperAdminSeeder.class);

    private final UsuariosRepository usuariosRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.superadmin.nombre}")
    private String nombre;

    @Value("${app.superadmin.usuario}")
    private String usuario;

    @Value("${app.superadmin.email}")
    private String email;

    @Value("${app.superadmin.password}")
    private String password;

    @Override
    public void run(String... args) {

        if (usuariosRepository.count() > 0) {
            return;
        }

        if (password == null || password.isBlank()) {
            log.warn("No se creó el SUPERADMIN: define app.superadmin.password (o APP_SUPERADMIN_PASSWORD).");
            return;
        }

        Usuarios superAdmin = new Usuarios();
        superAdmin.setNombre(nombre);
        superAdmin.setUsuario(usuario);
        superAdmin.setEmail(email);
        superAdmin.setPasswordHash(passwordEncoder.encode(password));
        superAdmin.setRol(Rol.SUPERADMIN);

        usuariosRepository.save(superAdmin);

        log.warn(
            "Se creó el SUPERADMIN por defecto (usuario='{}'). "
            + "Inicia sesión y cambia la contraseña, o define "
            + "APP_SUPERADMIN_PASSWORD antes del primer arranque en producción.",
            usuario
        );
    }
}
