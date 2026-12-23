package com.gestioncomercial.gestion_comercial.espacio.infrastructure.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.gestioncomercial.gestion_comercial.espacio.application.port.out.EspacioRepositoryPort;
import com.gestioncomercial.gestion_comercial.espacio.domain.model.Espacio;

// quien RESPONDE al puerto OUT usando JPA
@Component
public class EspacioJpaAdapter implements EspacioRepositoryPort {

    private final EspacioJpaRepository jpaRepository;

    public EspacioJpaAdapter(EspacioJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Espacio guardar(Espacio espacio) {
        return EspacioMapper.aDominio(jpaRepository.save(EspacioMapper.aEntity(espacio)));
    }

    @Override
    public Optional<Espacio> buscarPorId(Long id) {
        return jpaRepository.findById(id).map(EspacioMapper::aDominio);
    }

    @Override
    public List<Espacio> buscarPorProyecto(Long proyectoId) {
        return jpaRepository.findByProyectoIdOrderById(proyectoId).stream()
                .map(EspacioMapper::aDominio)
                .toList();
    }

    @Override
    public void borrar(Long id) {
        jpaRepository.deleteById(id);
    }
}
