package com.gaslac.arrendamientos.controller;

import java.time.LocalDateTime;

import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gaslac.arrendamientos.dto.ApiResponse;
import com.gaslac.arrendamientos.dto.CambioPasswordDTO;
import com.gaslac.arrendamientos.dto.CuentaDTO;
import com.gaslac.arrendamientos.dto.LoginRequestDTO;
import com.gaslac.arrendamientos.dto.LoginResponseDTO;
import com.gaslac.arrendamientos.security.AuthenticatedUser;
import com.gaslac.arrendamientos.security.JwtService;
import com.gaslac.arrendamientos.security.LoginAttemptService;
import com.gaslac.arrendamientos.security.SecurityUtils;
import com.gaslac.arrendamientos.service.CuentaService;
import com.gaslac.arrendamientos.service.DemoService;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.servlet.http.HttpServletRequest;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "Endpoints de autenticación")
public class AuthController {

    private final AuthenticationManager authenticationManager;

    private final JwtService jwtService;

    private final CuentaService cuentaService;

    private final DemoService demoService;

    private final LoginAttemptService loginAttempts;

    /**
     * Resumen actualizado de la cuenta autenticada y sus límites. El frontend
     * lo consulta al cargar la sesión y después de crear o borrar propiedades.
     */
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<?>> me() {

        CuentaDTO cuenta = cuentaService.resumen(SecurityUtils.getCurrentUser().getId());

        if (cuenta == null) {

            return ResponseEntity.status(401).body(
                    ApiResponse.builder()
                            .success(false)
                            .status(401)
                            .message("Sesión no válida o vencida. Inicia sesión nuevamente.")
                            .timestamp(LocalDateTime.now())
                            .build()
            );
        }

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .success(true)
                        .status(200)
                        .message("Datos de la cuenta.")
                        .data(cuenta)
                        .timestamp(LocalDateTime.now())
                        .build()
        );
    }

    /** Cambia la contraseña de la cuenta autenticada. */
    @PutMapping("/password")
    public ResponseEntity<ApiResponse<?>> cambiarPassword(@RequestBody CambioPasswordDTO request) {

        cuentaService.cambiarPassword(SecurityUtils.getCurrentUser().getId(), request);

        return Respuestas.de(200, "Contraseña actualizada correctamente.", null);

    }

    /** Entrada sin credenciales al panel SUPERADMIN, en solo lectura. */
    @PostMapping("/demo/superadmin")
    public ResponseEntity<ApiResponse<?>> demoSuperadmin() {
        return Respuestas.de(200, "Ingreso a la demo.", demoService.ingresarSuperadmin());
    }

    /** Entrada directa a la cuenta de propietario demo, sin credenciales. */
    @PostMapping("/demo")
    @SecurityRequirements
    public ResponseEntity<ApiResponse<?>> demo() {

        return Respuestas.de(200, "Ingreso a la demo.", demoService.ingresar());

    }

    @PostMapping("/login")
    @SecurityRequirements
    public ResponseEntity<ApiResponse<?>> login(@RequestBody LoginRequestDTO dto, HttpServletRequest request) {

        String ip = request.getRemoteAddr();

        long espera = loginAttempts.segundosBloqueado(ip, dto.getUsuario());

        if (espera > 0) {

            long minutos = (espera + 59) / 60;

            return ResponseEntity.status(429).body(
                    ApiResponse.builder()
                            .success(false)
                            .status(429)
                            .message("Demasiados intentos fallidos. Intenta de nuevo en " + minutos
                                    + (minutos == 1 ? " minuto." : " minutos."))
                            .timestamp(LocalDateTime.now())
                            .build()
            );

        }

        try {

            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(dto.getUsuario(), dto.getPassword())
            );

            AuthenticatedUser user = (AuthenticatedUser) authentication.getPrincipal();

            loginAttempts.registrarExito(ip, dto.getUsuario());

            String token = jwtService.generateToken(user);

            LoginResponseDTO data = new LoginResponseDTO(
                    token,
                    "Bearer",
                    user.getUsuario(),
                    user.getRol().name(),
                    jwtService.getExpirationMs(),
                    cuentaService.resumen(user.getId())
            );

            return ResponseEntity.ok(
                    ApiResponse.builder()
                            .success(true)
                            .status(200)
                            .message("Login exitoso.")
                            .data(data)
                            .timestamp(LocalDateTime.now())
                            .build()
            );

        } catch (BadCredentialsException ex) {

            loginAttempts.registrarFallo(ip, dto.getUsuario());

            return ResponseEntity.status(401).body(
                    ApiResponse.builder()
                            .success(false)
                            .status(401)
                            .message("Usuario o contraseña incorrectos.")
                            .timestamp(LocalDateTime.now())
                            .build()
            );

        } catch (DisabledException ex) {

            return ResponseEntity.status(403).body(
                    ApiResponse.builder()
                            .success(false)
                            .status(403)
                            .message("La cuenta se encuentra inactiva.")
                            .timestamp(LocalDateTime.now())
                            .build()
            );
        }
    }
}
