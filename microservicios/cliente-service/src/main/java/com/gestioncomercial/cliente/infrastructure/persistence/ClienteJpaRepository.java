package com.gestioncomercial.cliente.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

// Spring Data: genera las consultas (antes se llamaba ClienteRepository).
// No hace falta findByProvincia ni findBySector: /buscar filtra con Specifications
public interface ClienteJpaRepository
        extends JpaRepository<ClienteEntity, Long>, JpaSpecificationExecutor<ClienteEntity> {
}
