package com.gestioncomercial.gestion_comercial.config;

import java.io.IOException;
import java.time.LocalDateTime;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// cuando el PORTERO bloquea una petición, responde con el mismo formato de error que el resto de la API:
// { "status": ..., "mensaje": "...", "fecha": "..." }
// (el GlobalExceptionHandler no puede hacerlo: el portero actúa ANTES de llegar a los controllers)
@Component
public class RespuestaErrorSeguridad implements AuthenticationEntryPoint, AccessDeniedHandler {

    // 401: no hay token, es falso o ha caducado
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException e) throws IOException {
        response.setHeader("WWW-Authenticate", "Bearer"); // estándar HTTP: indica que hace falta un token
        escribir(response, HttpStatus.UNAUTHORIZED, "Falta el token o no es válido");
    }

    // 403: el token es válido, pero el rol no tiene permiso
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
            AccessDeniedException e) throws IOException {
        escribir(response, HttpStatus.FORBIDDEN, "No tienes permiso para realizar esta operación");
    }

    private void escribir(HttpServletResponse response, HttpStatus status, String mensaje) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("""
                {"status":%d,"mensaje":"%s","fecha":"%s"}""".formatted(status.value(), mensaje, LocalDateTime.now()));
    }
}
