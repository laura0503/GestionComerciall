package com.gestioncomercial.gestion_comercial.usuario.infrastructure.persistence;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// una sesión abierta (tabla refresh_tokens, migración V4). Guarda el HASH del token, no el token
@Entity
@Table(name = "refresh_tokens")
public class RefreshTokenEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String hash;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "expira_en", nullable = false)
    private Instant expiraEn;

    protected RefreshTokenEntity() {
    }

    public RefreshTokenEntity(String hash, Long usuarioId, Instant expiraEn) {
        this.hash = hash;
        this.usuarioId = usuarioId;
        this.expiraEn = expiraEn;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public Instant getExpiraEn() {
        return expiraEn;
    }
}
