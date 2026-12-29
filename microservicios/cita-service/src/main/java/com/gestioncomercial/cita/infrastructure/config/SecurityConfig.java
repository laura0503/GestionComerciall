package com.gestioncomercial.cita.infrastructure.config;

import java.time.Duration;
import java.nio.charset.StandardCharsets;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

import com.gestioncomercial.cita.infrastructure.exception.RespuestaErrorSeguridad;

// el "portero" de cita-service: las MISMAS reglas que tenía /api/citas en el monolito.
//
// Diferencia con el monolito: aquí NO hay login ni se firman tokens. Solo se COMPRUEBAN
// los que firma el monolito, con la misma clave (JWT_SECRETO). Por eso basta con un JwtDecoder
@Configuration
public class SecurityConfig {

    // 1. LAS REGLAS
    @Bean
    public SecurityFilterChain filtroSeguridad(HttpSecurity http, RespuestaErrorSeguridad respuestaError)
            throws Exception {
        http
                .csrf(csrf -> csrf.disable()) // API con tokens, sin cookies
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // estado del servicio: abierto
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll() // también liveness y readiness
                        // endpoints internos (solo lectura, true/false): los usa cliente-service,
                        // que no tiene token
                        .requestMatchers(HttpMethod.GET, "/internal/**").permitAll()
                        // documentación OpenAPI (la lee el Swagger del gateway): abierta, como en el
                        // monolito
                        .requestMatchers("/v3/api-docs/**").permitAll()
                        // BORRAR citas: solo ADMIN (igual que en el monolito)
                        .requestMatchers(HttpMethod.DELETE, "/api/**").hasRole("ADMIN")
                        // CONSULTAR: cualquiera con token, también MONTADOR
                        .requestMatchers(HttpMethod.GET, "/api/**").authenticated()
                        // CREAR y MODIFICAR (lo que queda de la API): MONTADOR no, solo mira
                        .requestMatchers("/api/**").hasAnyRole("ADMIN", "DISENADOR")
                        // cualquier otra ruta: con token válido
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(conversorRoles()))
                        .authenticationEntryPoint(respuestaError)
                        .accessDeniedHandler(respuestaError))
                .exceptionHandling(errores -> errores
                        .authenticationEntryPoint(respuestaError) // 401
                        .accessDeniedHandler(respuestaError)); // 403

        return http.build();
    }

    // 2. COMPROBAR tokens: misma clave y mismo algoritmo (HS256) que usa el
    // monolito para firmarlos
    @Bean
    public JwtDecoder jwtDecoder(@Value("${jwt.secreto}") String secreto) {
        SecretKey clave = new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(clave).macAlgorithm(MacAlgorithm.HS256).build();
        // margen de reloj de 5 s (por defecto son 60): con tokens de 1 minuto, 60 s de cortesía los alargarían al doble
        decoder.setJwtValidator(JwtValidators.createDefaultWithValidators(new JwtTimestampValidator(Duration.ofSeconds(5))));
        return decoder;
    }

    // 3. CÓMO SE LEE EL ROL: claim "rol" del token → ROLE_ADMIN / ROLE_DISENADOR / ROLE_MONTADOR
    // (igual que el monolito)
    @Bean
    public JwtAuthenticationConverter conversorRoles() {
        JwtGrantedAuthoritiesConverter permisos = new JwtGrantedAuthoritiesConverter();
        permisos.setAuthoritiesClaimName("rol");
        permisos.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter conversor = new JwtAuthenticationConverter();
        conversor.setJwtGrantedAuthoritiesConverter(permisos);
        return conversor;
    }
}
