package com.gestioncomercial.cita.infrastructure.persistence;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

// igual que tus repositorios: Spring genera las consultas por el nombre del método
public interface CitaJpaRepository extends JpaRepository<CitaEntity, Long> {
    List<CitaEntity> findByEmpresaId(Long empresaId); // WHERE empresa_id = ?

    List<CitaEntity> findByCompletadaFalse(); // WHERE completada = false

    // ¿tiene la empresa alguna cita? → true / false
    boolean existsByEmpresaId(Long empresaId);
}
