package com.gestioncomercial.gestion_comercial.usuario.infrastructure.persistence;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.gestioncomercial.gestion_comercial.usuario.application.port.out.SesionesPort;

// quien CUMPLE el puerto SesionesPort: guarda los refresh tokens en la tabla refresh_tokens
@Component
public class SesionesJpaAdapter implements SesionesPort {

    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final RefreshTokenJpaRepository repositorio;
    private final long diasValidez;

    public SesionesJpaAdapter(RefreshTokenJpaRepository repositorio,
            @Value("${jwt.dias-refresh}") long diasValidez) {
        this.repositorio = repositorio;
        this.diasValidez = diasValidez;
    }

    @Override
    public String abrir(Long usuarioId) {
        // 32 bytes aleatorios (imposible de adivinar) → texto apto para JSON y URLs
        byte[] bytes = new byte[32];
        ALEATORIO.nextBytes(bytes);
        String refreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        // se guarda SOLO su hash: el token en sí lo tiene únicamente el cliente
        repositorio.save(new RefreshTokenEntity(hash(refreshToken), usuarioId,
                Instant.now().plus(diasValidez, ChronoUnit.DAYS)));
        return refreshToken;
    }

    @Override
    @Transactional
    public Optional<Long> consumir(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return Optional.empty();
        }
        String hash = hash(refreshToken);
        Optional<RefreshTokenEntity> sesion = repositorio.findByHash(hash);
        // se borra SIEMPRE (válido o caducado): cada refresh token sirve una sola vez
        sesion.ifPresent(s -> repositorio.deleteByHash(hash));
        return sesion.filter(s -> s.getExpiraEn().isAfter(Instant.now()))
                .map(RefreshTokenEntity::getUsuarioId);
    }

    @Override
    public void cerrar(String refreshToken) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            repositorio.deleteByHash(hash(refreshToken));
        }
    }

    @Override
    public void cerrarTodas(Long usuarioId) {
        repositorio.deleteByUsuarioId(usuarioId);
    }

    // SHA-256 del token, en hexadecimal (64 caracteres)
    private static String hash(String refreshToken) {
        try {
            byte[] resumen = MessageDigest.getInstance("SHA-256")
                    .digest(refreshToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(resumen);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }
}
