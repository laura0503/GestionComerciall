package com.gestioncomercial.cita.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

import com.gestioncomercial.cita.application.port.out.CitaRepositoryPort;
import com.gestioncomercial.cita.domain.model.Cita;

// quien RESPONDE al puerto OUT. @Component = Spring lo crea y lo puede inyectar
@Component
public class CitaJpaAdapter implements CitaRepositoryPort {

    private final CitaJpaRepository jpaRepository;

    public CitaJpaAdapter(CitaJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Cita guardar(Cita cita) {
        // dominio → entity → BD → entity (ya con id) → dominio
        CitaEntity guardada = jpaRepository.save(CitaMapper.aEntity(cita));
        return CitaMapper.aDominio(guardada);
    }

    @Override
    public Optional<Cita> buscarPorId(Long id) {
        // si hay algo dentro del Optional, lo convierte a dominio
        return jpaRepository.findById(id).map(CitaMapper::aDominio);
    }

    @Override
    public List<Cita> buscarPorCliente(Long clienteId) {
        return jpaRepository.findByClienteId(clienteId).stream()
                .map(CitaMapper::aDominio)
                .toList();
    }

    @Override
    public List<Cita> buscarPendientes() {
        return jpaRepository.findByCompletadaFalse().stream()
                .map(CitaMapper::aDominio)
                .toList();
    }

    @Override
    public void borrar(Long id) {
        jpaRepository.deleteById(id);
    }

    @Override
    public List<Cita> buscarEntre(LocalDateTime inicio, LocalDateTime fin) {
        return jpaRepository.findByFechaGreaterThanEqualAndFechaLessThanOrderByFecha(inicio, fin).stream()
                .map(CitaMapper::aDominio)
                .toList();
    }

    @Override
    public boolean existeDeCliente(Long clienteId) {
        return jpaRepository.existsByClienteId(clienteId);
    }
}
