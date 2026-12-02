package com.gestioncomercial.gestion_comercial.contacto.infrastructure.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.gestioncomercial.gestion_comercial.contacto.application.port.out.ContactoRepositoryPort;
import com.gestioncomercial.gestion_comercial.contacto.domain.model.Contacto;

// quien RESPONDE al puerto OUT usando JPA.
// Ya no necesita el repositorio de empresas: el contacto guarda solo el empresaId
@Component
public class ContactoJpaAdapter implements ContactoRepositoryPort {

    private final ContactoJpaRepository jpaRepository;

    public ContactoJpaAdapter(ContactoJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Contacto guardar(Contacto contacto) {
        return ContactoMapper.aDominio(jpaRepository.save(ContactoMapper.aEntity(contacto)));
    }

    @Override
    public Optional<Contacto> buscarPorId(Long id) {
        return jpaRepository.findById(id).map(ContactoMapper::aDominio);
    }

    @Override
    public List<Contacto> buscarTodos() {
        return aDominio(jpaRepository.findAll());
    }

    @Override
    public List<Contacto> buscarPorEmpresa(Long empresaId) {
        return aDominio(jpaRepository.findByEmpresaId(empresaId));
    }

    @Override
    public void borrar(Long id) {
        jpaRepository.deleteById(id);
    }

    private List<Contacto> aDominio(List<ContactoEntity> entities) {
        return entities.stream().map(ContactoMapper::aDominio).toList();
    }
}
