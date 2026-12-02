package com.gestioncomercial.gestion_comercial.config;

import java.nio.charset.StandardCharsets;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

// la clave y el algoritmo de los tokens, en UN SOLO SITIO.
// El que FIRMA (JwtGeneradorTokenAdapter) y el que COMPRUEBA (SecurityConfig) usan lo mismo
@Configuration
public class JwtConfig {

    // algoritmo de firma: lo usan tanto el encoder como el decoder
    public static final MacAlgorithm ALGORITMO = MacAlgorithm.HS256;

    // la clave secreta, construida una sola vez a partir de JWT_SECRETO
    @Bean
    public SecretKey claveJwt(@Value("${jwt.secreto}") String secreto) {
        return new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    // FIRMAR tokens (al hacer login)
    @Bean
    public JwtEncoder jwtEncoder(SecretKey claveJwt) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(claveJwt));
    }

    // COMPROBAR tokens (en cada petición)
    @Bean
    public JwtDecoder jwtDecoder(SecretKey claveJwt) {
        return NimbusJwtDecoder.withSecretKey(claveJwt).macAlgorithm(ALGORITMO).build();
    }
}
