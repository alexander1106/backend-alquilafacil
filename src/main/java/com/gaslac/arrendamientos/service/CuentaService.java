package com.gaslac.arrendamientos.service;

import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gaslac.arrendamientos.dto.CambioPasswordDTO;
import com.gaslac.arrendamientos.dto.CuentaDTO;
import com.gaslac.arrendamientos.entity.Planes;
import com.gaslac.arrendamientos.entity.Usuarios;
import com.gaslac.arrendamientos.exception.AccesoDenegadoException;
import com.gaslac.arrendamientos.exception.RecursoNoEncontradoException;
import com.gaslac.arrendamientos.exception.ReglaNegocioException;
import com.gaslac.arrendamientos.repository.HabitacionesRepository;
import com.gaslac.arrendamientos.repository.PropiedadesRepository;
import com.gaslac.arrendamientos.repository.UsuariosRepository;
import com.gaslac.arrendamientos.security.Rol;

import lombok.RequiredArgsConstructor;

/**
 * Arma el resumen de una cuenta con sus límites y su uso actual, para que
 * el frontend sepa qué le permite (y qué le falta) a un propietario.
 */
@Service
@RequiredArgsConstructor
public class CuentaService {

    private final UsuariosRepository usuariosRepository;

    private final PropiedadesRepository propiedadesRepository;

    private final HabitacionesRepository habitacionesRepository;

    private final PasswordEncoder passwordEncoder;


    private static final int PASSWORD_MIN = 8;

    private static final int PASSWORD_MAX_BYTES = 72;

    @Value("${app.demo.usuario}")
    private String usuarioDemo;


    /**
     * Máximo de propiedades que puede tener un propietario: es el límite de
     * su plan. null significa sin límite (plan en 999 o cuenta sin plan).
     */
    public Integer propiedadesPermitidas(Usuarios u) {

        if (u.getPlan() != null
                && u.getPlan().getPropiedadesLimite() != null
                && u.getPlan().getPropiedadesLimite() < Planes.ILIMITADO) {
            return u.getPlan().getPropiedadesLimite();
        }

        return null;
    }


    /**
     * Máximo de habitaciones que puede tener un propietario: es el límite de
     * cuartos de su plan. null significa sin límite (plan en 999 o sin plan).
     */
    public Integer habitacionesPermitidas(Usuarios u) {

        if (u.getPlan() != null
                && u.getPlan().getCuartosLimite() != null
                && u.getPlan().getCuartosLimite() < Planes.ILIMITADO) {
            return u.getPlan().getCuartosLimite();
        }

        return null;
    }


    /**
     * Cambia la contraseña de la cuenta autenticada. Los errores de validación
     * son 400 (nunca 401: el frontend cerraría la sesión). La cuenta demo no
     * puede cambiarla.
     */
    @Transactional
    public void cambiarPassword(Long usuarioId, CambioPasswordDTO dto) {

        Usuarios u = usuariosRepository.findById(usuarioId).orElse(null);

        if (u == null) {
            throw new RecursoNoEncontradoException("Cuenta no encontrada.");
        }

        if (u.getUsuario().equalsIgnoreCase(usuarioDemo)) {
            throw new AccesoDenegadoException("La cuenta demo no permite cambiar la contraseña.");
        }

        String actual = dto.getPasswordActual();
        String nueva = dto.getPasswordNueva();

        if (actual == null || actual.isEmpty()) {
            throw new ReglaNegocioException("Ingresa tu contraseña actual.");
        }

        if (nueva == null || nueva.length() < PASSWORD_MIN) {
            throw new ReglaNegocioException("La nueva contraseña debe tener al menos " + PASSWORD_MIN + " caracteres.");
        }

        // BCrypt solo lee los primeros 72 bytes: más largo se truncaría sin avisar.
        if (nueva.getBytes(StandardCharsets.UTF_8).length > PASSWORD_MAX_BYTES) {
            throw new ReglaNegocioException("La nueva contraseña es demasiado larga.");
        }

        if (!passwordEncoder.matches(actual, u.getPasswordHash())) {
            throw new ReglaNegocioException("La contraseña actual no es correcta.");
        }

        if (nueva.equals(actual)) {
            throw new ReglaNegocioException("La nueva contraseña debe ser distinta de la actual.");
        }

        u.setPasswordHash(passwordEncoder.encode(nueva));

        usuariosRepository.save(u);

    }



    @Transactional(readOnly = true)
    public CuentaDTO resumen(Long usuarioId) {

        Usuarios u = usuariosRepository.findById(usuarioId).orElse(null);

        if (u == null) {
            return null;
        }

        CuentaDTO.CuentaDTOBuilder dto = CuentaDTO.builder()
                .id(u.getId())
                .usuario(u.getUsuario())
                .nombre(u.getNombre())
                .rol(u.getRol().name())
                .email(u.getEmail())
                .telefono(u.getTelefono())
                .ciudadNombre(u.getCiudad() != null ? u.getCiudad().getNombre() : null);

        // El SUPERADMIN no tiene límites.
        if (u.getRol() != Rol.ADMINISTRADOR) {
            return dto.puedeAgregarPropiedad(true)
                      .puedeAgregarHabitacion(true)
                      .build();
        }

        long actuales = propiedadesRepository.countByPropietarioId(u.getId());

        Integer permitidas = propiedadesPermitidas(u);

        Integer disponibles = permitidas == null
                ? null
                : (int) Math.max(0, permitidas - actuales);

        boolean puedeAgregar = permitidas == null || actuales < permitidas;

        long cuartosActuales = habitacionesRepository.countByPropiedadPropietarioId(u.getId());

        Integer cuartosPermitidos = habitacionesPermitidas(u);

        Integer cuartosDisponibles = cuartosPermitidos == null
                ? null
                : (int) Math.max(0, cuartosPermitidos - cuartosActuales);

        boolean puedeAgregarHabitacion =
                cuartosPermitidos == null || cuartosActuales < cuartosPermitidos;

        if (u.getPlan() != null) {
            dto.planId(u.getPlan().getId())
               .planNombre(u.getPlan().getNombre())
               .cuartosPermitidos(u.getPlan().getCuartosLimite())
               .propiedadesLimitePlan(u.getPlan().getPropiedadesLimite());
        }

        return dto
                .propiedadesPermitidas(permitidas)
                .propiedadesActuales(actuales)
                .propiedadesDisponibles(disponibles)
                .puedeAgregarPropiedad(puedeAgregar)
                .cuartosActuales(cuartosActuales)
                .cuartosDisponibles(cuartosDisponibles)
                .puedeAgregarHabitacion(puedeAgregarHabitacion)
                .estadoPagoPlan(u.getEstadoPagoPlan() != null
                        ? u.getEstadoPagoPlan().name()
                        : null)
                .build();
    }

}
