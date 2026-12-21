package com.gestioncomercial.gestion_comercial.proyecto.infrastructure.persistence;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.gestioncomercial.gestion_comercial.proyecto.domain.model.Fase;

// Spring Data (antes se llamaba ProyectoRepository)
public interface ProyectoJpaRepository extends JpaRepository<ProyectoEntity, Long> {

    // SELECT * FROM PROYECTO WHERE EMPRESA_ID = ?
    List<ProyectoEntity> findByEmpresaId(Long empresaId);

    // SELECT * FROM PROYECTO WHERE FASE = ? ORDER BY ... LIMIT ... OFFSET ...
    // (con Pageable, Spring Data añade solo la paginación y el COUNT)
    Page<ProyectoEntity> findByFase(Fase fase, Pageable pageable);

    // ¿tiene la empresa algun proyecto? → true / false
    boolean existsByEmpresaId(Long empresaId);

    // ¿aparece el contacto en algun proyecto? → true / false
    boolean existsByContactoId(Long contactoId);
}
