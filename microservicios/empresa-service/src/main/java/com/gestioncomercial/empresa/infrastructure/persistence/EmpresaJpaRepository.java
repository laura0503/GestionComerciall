package com.gestioncomercial.empresa.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

// Spring Data: genera las consultas (antes se llamaba EmpresaRepository).
// No hace falta findByProvincia ni findBySector: /buscar filtra con Specifications
public interface EmpresaJpaRepository
        extends JpaRepository<EmpresaEntity, Long>, JpaSpecificationExecutor<EmpresaEntity> {
}
