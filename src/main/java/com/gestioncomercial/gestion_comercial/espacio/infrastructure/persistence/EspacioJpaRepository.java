package com.gestioncomercial.gestion_comercial.espacio.infrastructure.persistence;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// Spring Data
public interface EspacioJpaRepository extends JpaRepository<EspacioEntity, Long> {

    // SELECT * FROM espacio WHERE proyecto_id = ? ORDER BY id
    List<EspacioEntity> findByProyectoIdOrderById(Long proyectoId);

    // el PRIMER espacio (el de id más bajo) de cada uno de esos proyectos, en UNA consulta.
    // Así el tablero no hace una consulta por pósit (el problema "N+1")
    @Query("""
            SELECT e FROM EspacioEntity e
            WHERE e.proyectoId IN :proyectoIds
              AND e.id = (SELECT MIN(e2.id) FROM EspacioEntity e2 WHERE e2.proyectoId = e.proyectoId)
            """)
    List<EspacioEntity> buscarPrimeros(@Param("proyectoIds") Collection<Long> proyectoIds);
}
