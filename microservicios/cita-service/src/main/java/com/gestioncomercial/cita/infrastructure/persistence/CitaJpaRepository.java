package com.gestioncomercial.cita.infrastructure.persistence;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

// igual que tus repositorios: Spring genera las consultas por el nombre del método
public interface CitaJpaRepository extends JpaRepository<CitaEntity, Long> {
    List<CitaEntity> findByClienteId(Long clienteId); // WHERE cliente_id = ?

    List<CitaEntity> findByCompletadaFalse(); // WHERE completada = false

    // ¿tiene el cliente alguna cita? → true / false


            boolean existsByClienteId(Long clienteId);

        // WHERE fecha >= ? AND fecha < ? ORDER BY fecha
    List<CitaEntity> findByFechaGreaterThanEqualAndFechaLessThanOrderByFecha(LocalDateTime inicio, LocalDateTime fin);
}
