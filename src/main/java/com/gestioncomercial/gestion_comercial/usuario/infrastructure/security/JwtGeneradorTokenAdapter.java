package com.gestioncomercial.gestion_comercial.usuario.infrastructure.security;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import com.gestioncomercial.gestion_comercial.config.JwtConfig;
import com.gestioncomercial.gestion_comercial.usuario.application.port.out.GeneradorTokenPort;
import com.gestioncomercial.gestion_comercial.usuario.domain.model.Usuario;

// quien RESPONDE al puerto de tokens, generando un JWT firmado
@Component
public class JwtGeneradorTokenAdapter implements GeneradorTokenPort {

    private final JwtEncoder encoder;
    private final long minutosValidez;

    // el encoder (con la clave secreta) viene de JwtConfig: la clave se construye en un solo sitio
    public JwtGeneradorTokenAdapter(JwtEncoder encoder, @Value("${jwt.minutos-validez}") long minutosValidez) {
        this.encoder = encoder;
        this.minutosValidez = minutosValidez;
    }

    @Override
    public String generar(Usuario usuario) {
        Instant ahora = Instant.now();

        // los "claims": los datos que viajan DENTRO del token
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("gestion-comercial") // quién lo emite
                .subject(usuario.getEmail()) // de quién es
                .claim("rol", usuario.getRol().name()) // qué puede hacer
                .issuedAt(ahora) // cuándo se creó
                .expiresAt(ahora.plus(minutosValidez, ChronoUnit.MINUTES)) // cuándo caduca
                .build();

        JwsHeader cabecera = JwsHeader.with(JwtConfig.ALGORITMO).build(); // el mismo algoritmo que el decoder

        return encoder.encode(JwtEncoderParameters.from(cabecera, claims)).getTokenValue();
    }
}
