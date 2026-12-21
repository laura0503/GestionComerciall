package com.gestioncomercial.gestion_comercial.copiacliente.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CopiaClienteJpaRepository extends JpaRepository<CopiaClienteEntity, Long> {
}