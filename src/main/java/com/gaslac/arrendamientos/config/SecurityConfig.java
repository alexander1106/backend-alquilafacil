package com.gaslac.arrendamientos.config;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.gaslac.arrendamientos.security.JwtAuthenticationFilter;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

        http
            .csrf(csrf -> csrf.disable())

            // CORS centralizado (ver corsConfigurationSource): reemplaza los @CrossOrigin("*") de cada controller.
            .cors(Customizer.withDefaults())

            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

            .authorizeHttpRequests(auth -> auth

                // ==========================================
                // 🔓 PREFLIGHT CORS
                // ==========================================

                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                // ==========================================
                // 🔓 /error
                // Si un controlador lanza una excepción, Spring redirige a
                // /error. Sin esto ese redireccionamiento se bloquea y un
                // error 500 real llega al cliente disfrazado de 403.
                // ==========================================

                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()

                // ==========================================
                // 🔓 APIS PÚBLICAS
                // ==========================================

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/auth/login",
                    "/api/auth/demo",
                    "/api/auth/demo/superadmin"
                ).permitAll()

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/cuartos",
                    "/api/cuartos/**"
                ).permitAll()

                // ==========================================
                // 🔓 HEALTH CHECK
                // Para balanceadores y Docker. Solo el estado,
                // sin detalles (ver application-prod.properties).
                // ==========================================

                .requestMatchers(
                    HttpMethod.GET,
                    "/actuator/health",
                    "/actuator/health/**"
                ).permitAll()

                // ==========================================
                // 🔓 SWAGGER
                // ==========================================

                .requestMatchers(
                    "/swagger-ui/**",
                    "/swagger-ui.html",
                    "/v3/api-docs/**"
                ).permitAll()

                // ==========================================
                // 🔓 FOTOS SUBIDAS (solo lectura)
                // Las imágenes de las habitaciones se cargan con
                // <img src>, que no envía el token. Los nombres son
                // UUID aleatorios y solo se sirven imágenes.
                // ==========================================

                .requestMatchers(
                    HttpMethod.GET,
                    "/uploads/**"
                ).permitAll()

                // ==========================================
                // 🔒 CATÁLOGOS GLOBALES (ciudades, planes)
                // Lectura: ambos roles. Escritura: solo SUPERADMIN.
                // ==========================================

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/ciudades", "/api/ciudades/**",
                    "/api/planes", "/api/planes/**"
                ).hasAnyRole("SUPERADMIN", "ADMINISTRADOR")

                .requestMatchers(
                    "/api/ciudades", "/api/ciudades/**",
                    "/api/planes", "/api/planes/**"
                ).hasRole("SUPERADMIN")

                // ==========================================
                // 🔒 PROPIETARIOS (cuentas de administrador)
                // Gestión exclusiva del SUPERADMIN.
                // ==========================================

                .requestMatchers(
                    "/api/propietarios", "/api/propietarios/**"
                ).hasRole("SUPERADMIN")

                // ==========================================
                // 🔒 PROPIEDADES
                // Ambos roles acceden; el filtrado por dueño
                // (cada ADMINISTRADOR solo ve las suyas) se
                // aplica en el service.
                // ==========================================

                .requestMatchers(
                    "/api/propiedades", "/api/propiedades/**"
                ).hasAnyRole("SUPERADMIN", "ADMINISTRADOR")

                // ==========================================
                // 🔒 HABITACIONES
                // Ambos roles acceden; el filtrado por dueño (cada
                // ADMINISTRADOR solo gestiona las habitaciones de sus
                // propiedades) se aplica en el service.
                // ==========================================

                .requestMatchers(
                    "/api/habitaciones", "/api/habitaciones/**"
                ).hasAnyRole("SUPERADMIN", "ADMINISTRADOR")

                // ==========================================
                // 🔒 INQUILINOS
                // Ambos roles acceden; el filtrado por dueño (cada
                // ADMINISTRADOR solo gestiona los inquilinos de las
                // habitaciones de sus propiedades) se aplica en el service.
                // ==========================================

                .requestMatchers(
                    "/api/inquilinos", "/api/inquilinos/**"
                ).hasAnyRole("SUPERADMIN", "ADMINISTRADOR")

                // ==========================================
                // 🔒 MANTENIMIENTO
                // Ambos roles acceden; el filtrado por dueño (cada
                // ADMINISTRADOR solo gestiona los tickets de sus
                // propiedades) se aplica en el service.
                // ==========================================

                .requestMatchers(
                    "/api/mantenimiento", "/api/mantenimiento/**"
                ).hasAnyRole("SUPERADMIN", "ADMINISTRADOR")

                // ==========================================
                // 🔒 CONTRATOS
                // Ambos roles acceden; el filtrado por dueño (cada
                // ADMINISTRADOR solo gestiona los contratos de sus
                // propiedades) se aplica en el service.
                // ==========================================

                .requestMatchers(
                    "/api/contratos", "/api/contratos/**"
                ).hasAnyRole("SUPERADMIN", "ADMINISTRADOR")

                // ==========================================
                // 🔒 PAGOS
                // Ambos roles acceden; el filtrado por dueño (cada
                // ADMINISTRADOR solo gestiona los pagos de los inquilinos
                // de sus propiedades) se aplica en el service.
                // ==========================================

                .requestMatchers(
                    "/api/pagos", "/api/pagos/**"
                ).hasAnyRole("SUPERADMIN", "ADMINISTRADOR")

                // ==========================================
                // 🔒 GASTOS
                // Ambos roles acceden; el filtrado por dueño (cada
                // ADMINISTRADOR solo gestiona los gastos de sus
                // propiedades) se aplica en el service.
                // ==========================================

                .requestMatchers(
                    "/api/gastos", "/api/gastos/**"
                ).hasAnyRole("SUPERADMIN", "ADMINISTRADOR")

                // ==========================================
                // 🔒 PAGOS DE PLATAFORMA
                // Cobro de las suscripciones de los propietarios.
                // Gestión exclusiva del SUPERADMIN.
                // ==========================================

                .requestMatchers(
                    "/api/pagos-plataforma", "/api/pagos-plataforma/**"
                ).hasRole("SUPERADMIN")

                // ==========================================
                // 🔒 SOPORTE
                // Ambos roles acceden; el service decide: el
                // ADMINISTRADOR crea y ve solo sus consultas, el
                // SUPERADMIN ve todas y las responde.
                // ==========================================

                .requestMatchers(
                    "/api/soporte", "/api/soporte/**"
                ).hasAnyRole("SUPERADMIN", "ADMINISTRADOR")

                // ==========================================
                // 🔒 DEMO
                // Estado y reinicio de la cuenta demo.
                // Gestión exclusiva del SUPERADMIN.
                // ==========================================

                .requestMatchers(
                    "/api/demo", "/api/demo/**"
                ).hasRole("SUPERADMIN")

                // ==========================================
                // 🔒 TAREAS AUTOMÁTICAS
                // Ejecución manual. Solo el SUPERADMIN.
                // ==========================================

                .requestMatchers(
                    "/api/tareas/**"
                ).hasRole("SUPERADMIN")

                // ==========================================
                // 🔒 RESTO PRIVADO
                // ==========================================

                .anyRequest().authenticated()
            )

            // Sin token / token inválido o vencido -> 401.
            // Con sesión válida pero sin el rol necesario -> 403.
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((request, response, e) ->
                    escribirError(response, 401,
                        "Sesión no válida o vencida. Inicia sesión nuevamente."))
                .accessDeniedHandler((request, response, e) ->
                    escribirError(response, 403,
                        "No tienes permisos para realizar esta acción."))
            )

            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)

            .formLogin(form -> form.disable())

            .httpBasic(basic -> basic.disable());

        return http.build();
    }

    private static void escribirError(HttpServletResponse response, int status, String mensaje)
            throws IOException {

        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(
            "{\"success\":false,\"status\":" + status
            + ",\"message\":\"" + mensaje + "\""
            + ",\"timestamp\":\"" + LocalDateTime.now() + "\"}"
        );
    }

    /** Orígenes permitidos para llamar a la API desde el navegador (app.cors.allowed-origins). */
    @Value("${app.cors.allowed-origins}")
    private List<String> allowedOrigins;

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(allowedOrigins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);

        return source;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
