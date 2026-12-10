package com.gestioncomercial.gestion_comercial.usuario.infrastructure.persistence;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Transactional;

public interface RefreshTokenJpaRepository extends JpaRepository<RefreshTokenEntity, Long> {

    Optional<RefreshTokenEntity> findByHash(String hash);

    @Transactional
    @Modifying
    void deleteByHash(String hash);

    @Transactional
    @Modifying
    void deleteByUsuarioId(Long usuarioId);
}
