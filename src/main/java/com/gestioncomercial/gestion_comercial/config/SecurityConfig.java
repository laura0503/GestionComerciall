package com.gestioncomercial.gestion_comercial.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

// el "portero" de la API: decide qué peticiones pasan y cuáles no.
// La clave y el JwtDecoder que comprueba los tokens están en JwtConfig
@Configuration
public class SecurityConfig {

    // 1. LAS REGLAS: qué se puede hacer sin token y qué no
    @Bean
    public SecurityFilterChain filtroSeguridad(HttpSecurity http, RespuestaErrorSeguridad respuestaError)
            throws Exception {
        http
                // CSRF protege formularios web con cookies; nuestra API usa tokens, no cookies
                .csrf(csrf -> csrf.disable())

                // STATELESS: el servidor no se acuerda de nadie; cada petición trae su token
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                .authorizeHttpRequests(auth -> auth
                        // login: abierto (si no, nadie podría conseguir un token)
                        .requestMatchers("/api/auth/login").permitAll()
                        // renovar el token y cerrar sesión: abiertos (el token ya puede haber caducado;
                        // lo que demuestra quién eres es el refreshToken del cuerpo)
                        .requestMatchers("/api/auth/refresh", "/api/auth/logout").permitAll()
                        // crear usuarios: solo ADMIN
                        .requestMatchers("/api/auth/registro").hasRole("ADMIN")
                        // cambiar MI contraseña: cualquier usuario con token (va ANTES que la siguiente)
                        .requestMatchers("/api/usuarios/yo/**").authenticated()
                        // el equipo, para asignar citas: también DISENADOR (va ANTES que la siguiente)
                        .requestMatchers(HttpMethod.GET, "/api/usuarios/equipo").hasAnyRole("ADMIN", "DISENADOR")
                        // gestión de usuarios (listar, rol, activar/desactivar): solo ADMIN
                        .requestMatchers("/api/usuarios/**").hasRole("ADMIN")
                        // Swagger: abierto, para poder ver la documentación
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        // estado de la app: abierto (lo consultan Docker y Kubernetes)
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll() // también liveness y readiness
                        // endpoints internos para otros servicios (cliente-service): abiertos y SOLO GET.
                        // Solo responden true/false. En producción se protegerían de otra forma
                        // (red privada entre servicios o un token propio de servicio)
                        .requestMatchers(HttpMethod.GET, "/internal/**").permitAll()
                        // borrar contactos y espacios: también DISENADOR (va ANTES que la regla general)
                        .requestMatchers(HttpMethod.DELETE, "/api/contactos/*", "/api/proyectos/*/espacios/*")
                        .hasAnyRole("ADMIN", "DISENADOR")
                        // BORRAR lo demás: solo ADMIN
                        .requestMatchers(HttpMethod.DELETE, "/api/**").hasRole("ADMIN")
                        // CONSULTAR: cualquiera con token, también MONTADOR
                        .requestMatchers(HttpMethod.GET, "/api/**").authenticated()
                        // CREAR y MODIFICAR (lo que queda de la API): MONTADOR no, solo mira
                        .requestMatchers("/api/**").hasAnyRole("ADMIN", "DISENADOR")
                        // cualquier otra ruta: con token válido (siempre la ÚLTIMA)
                        .anyRequest().authenticated())

                // los tokens que llegan son JWT: compruébalos con el jwtDecoder y lee el rol con conversorRoles.
                // Si el portero bloquea (401/403), responde con nuestro formato de error
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(conversorRoles()))
                        .authenticationEntryPoint(respuestaError)
                        .accessDeniedHandler(respuestaError))
                .exceptionHandling(errores -> errores
                        .authenticationEntryPoint(respuestaError) // 401
                        .accessDeniedHandler(respuestaError)); // 403

        return http.build();
    }

    // 2. CÓMO SE LEE EL ROL: claim "rol" del token → permiso "ROLE_ADMIN", "ROLE_DISENADOR" o "ROLE_MONTADOR"
    @Bean
    public JwtAuthenticationConverter conversorRoles() {
        JwtGrantedAuthoritiesConverter permisos = new JwtGrantedAuthoritiesConverter();
        permisos.setAuthoritiesClaimName("rol"); // en qué dato del token tiene que buscar el rol
        permisos.setAuthorityPrefix("ROLE_"); // le pone "ROLE_" delante: DISENADOR → ROLE_DISENADOR

        JwtAuthenticationConverter conversor = new JwtAuthenticationConverter();
        conversor.setJwtGrantedAuthoritiesConverter(permisos);
        return conversor;
    }
}
