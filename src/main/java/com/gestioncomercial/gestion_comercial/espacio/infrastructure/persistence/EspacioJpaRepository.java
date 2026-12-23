package com.gestioncomercial.gestion_comercial.espacio.infrastructure.persistence;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

// Spring Data
public interface EspacioJpaRepository extends JpaRepository<EspacioEntity, Long> {

    // SELECT * FROM espacio WHERE proyecto_id = ? ORDER BY id
    List<EspacioEntity> findByProyectoIdOrderById(Long proyectoId);
}
