package com.gaslac.arrendamientos.security;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    @Value("${app.demo.enabled}")
    private boolean demoEnabled;

    @Value("${app.demo.superadmin.enabled}")
    private boolean demoSuperadminEnabled;

    @Value("${app.demo.superadmin.usuario}")
    private String demoSuperadmin;

    /** La cuenta demo del SUPERADMIN solo puede leer (y volver a iniciar sesión). */
    private boolean escrituraProhibida(HttpServletRequest request) {
        String metodo = request.getMethod();
        String ruta = request.getRequestURI().substring(request.getContextPath().length());
        return !(metodo.equals("GET") || metodo.equals("HEAD") || metodo.equals("OPTIONS")
                || ruta.equals("/api/auth/login")
                || ruta.equals("/api/auth/demo")
                || ruta.equals("/api/auth/demo/superadmin"));
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith("Bearer ")) {

            String token = header.substring(7);

            try {
                Claims claims = jwtService.parseClaims(token);

                Long id = claims.get("id", Long.class);
                String usuario = claims.getSubject();
                Rol rol = Rol.valueOf(claims.get("rol", String.class));

                if (rol == Rol.SUPERADMIN && demoSuperadmin.equalsIgnoreCase(usuario)) {

                    if (!demoEnabled || !demoSuperadminEnabled) {
                        filterChain.doFilter(request, response);
                        return;
                    }

                    if (escrituraProhibida(request)) {
                        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                        response.setContentType("application/json;charset=UTF-8");
                        response.getWriter().write("{\"success\":false,\"status\":403,"
                                + "\"message\":\"Modo demo: solo lectura, no se guardan cambios.\",\"data\":null}");
                        return;
                    }
                }

                AuthenticatedUser principal =
                        new AuthenticatedUser(id, usuario, null, rol, true);

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                principal, null, principal.getAuthorities()
                        );

                SecurityContextHolder.getContext().setAuthentication(authentication);

            } catch (JwtException | IllegalArgumentException ex) {
                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }
}
