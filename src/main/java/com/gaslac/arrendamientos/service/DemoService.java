package com.gaslac.arrendamientos.service;


import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.gaslac.arrendamientos.config.DemoSeeder;
import com.gaslac.arrendamientos.dto.DemoEstadoDTO;
import com.gaslac.arrendamientos.dto.LoginResponseDTO;
import com.gaslac.arrendamientos.entity.Usuarios;
import com.gaslac.arrendamientos.exception.RecursoNoEncontradoException;
import com.gaslac.arrendamientos.entity.Usuarios.EstadoCuenta;
import com.gaslac.arrendamientos.repository.UsuariosRepository;
import com.gaslac.arrendamientos.security.AuthenticatedUser;
import com.gaslac.arrendamientos.security.JwtService;
import com.gaslac.arrendamientos.security.Rol;

import lombok.RequiredArgsConstructor;

/**
 * Entrada directa a la cuenta de propietario demo (la crea el DemoSeeder),
 * sin pedir credenciales. Solo emite sesión para esa cuenta y únicamente si
 * app.demo.enabled=true; en producción se apaga con APP_DEMO_ENABLED=false.
 */
@Service
@RequiredArgsConstructor
public class DemoService {

    private final UsuariosRepository usuariosRepository;

    private final JwtService jwtService;

    private final CuentaService cuentaService;

    private final DemoSeeder demoSeeder;

    @Value("${app.demo.enabled}")
    private boolean enabled;

    @Value("${app.demo.usuario}")
    private String usuario;


    public LoginResponseDTO ingresar(){

        if(!enabled){

            throw new RecursoNoEncontradoException("La demo no está disponible.");

        }

        Usuarios demo = usuariosRepository.findByUsuarioIgnoreCase(usuario)
                .filter(u -> u.getRol() == Rol.ADMINISTRADOR)
                .filter(u -> u.getEstadoCuenta() == EstadoCuenta.activo)
                .orElse(null);

        if(demo == null){

            throw new RecursoNoEncontradoException("La demo no está disponible.");

        }


        AuthenticatedUser user = new AuthenticatedUser(
                demo.getId(),
                demo.getUsuario(),
                demo.getPasswordHash(),
                demo.getRol(),
                true
        );

        LoginResponseDTO data = new LoginResponseDTO(
                jwtService.generateToken(user),
                "Bearer",
                user.getUsuario(),
                user.getRol().name(),
                jwtService.getExpirationMs(),
                cuentaService.resumen(user.getId())
        );
        return data;

    }


    /** Estado de la demo para el panel del SUPERADMIN. */
    public DemoEstadoDTO estado(){

        return DemoEstadoDTO.builder()
                .habilitada(enabled)
                .usuario(usuario)
                .creada(usuariosRepository.existsByUsuarioIgnoreCase(usuario))
                .build();

    }


    /** Deja la cuenta demo como recién creada (solo el SUPERADMIN llega aquí). */
    public DemoEstadoDTO reiniciar(){

        if(!enabled){

            throw new RecursoNoEncontradoException("La demo no está habilitada en este entorno.");

        }

        demoSeeder.reiniciar();

        return estado();

    }

}
