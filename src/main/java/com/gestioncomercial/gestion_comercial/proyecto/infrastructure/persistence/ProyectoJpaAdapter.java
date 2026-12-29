package com.gestioncomercial.gestion_comercial.proyecto.infrastructure.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import com.gestioncomercial.gestion_comercial.compartido.Pagina;
import com.gestioncomercial.gestion_comercial.contacto.infrastructure.persistence.ContactoEntity;
import com.gestioncomercial.gestion_comercial.contacto.infrastructure.persistence.ContactoJpaRepository;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.out.ProyectoRepositoryPort;
import com.gestioncomercial.gestion_comercial.proyecto.domain.model.Fase;
import com.gestioncomercial.gestion_comercial.proyecto.domain.model.Proyecto;

// quien RESPONDE al puerto OUT usando JPA
@Component
public class ProyectoJpaAdapter implements ProyectoRepositoryPort {

    private final ProyectoJpaRepository jpaRepository;
    private final ContactoJpaRepository contactoJpaRepository;

    public ProyectoJpaAdapter(ProyectoJpaRepository jpaRepository,
            ContactoJpaRepository contactoJpaRepository) {
        this.jpaRepository = jpaRepository;
        this.contactoJpaRepository = contactoJpaRepository;
    }

    @Override
    public Proyecto guardar(Proyecto proyecto) {
        // referencia (sin SELECT) para rellenar la clave foránea del contacto.
        // El cliente ya no la necesita: se guarda solo su id
        ContactoEntity contacto = proyecto.getContactoId() != null
                ? contactoJpaRepository.getReferenceById(proyecto.getContactoId())
                : null;
        ProyectoEntity guardado = jpaRepository.save(ProyectoMapper.aEntity(proyecto, contacto));
        return ProyectoMapper.aDominio(guardado);
    }

    @Override
    public Optional<Proyecto> buscarPorId(Long id) {
        return jpaRepository.findById(id).map(ProyectoMapper::aDominio);
    }

    @Override
    public Pagina<Proyecto> buscarTodos(int pagina, int tamano, String ordenarPor) {
        return aPagina(jpaRepository.findAll(PageRequest.of(pagina, tamano, Sort.by(ordenarPor))));
    }

    @Override
    public Pagina<Proyecto> buscarPorFase(Fase fase, int pagina, int tamano, String ordenarPor) {
        return aPagina(jpaRepository.findByFase(fase, PageRequest.of(pagina, tamano, Sort.by(ordenarPor))));
    }

    @Override
    public List<Proyecto> buscarPorCliente(Long clienteId) {
        return aDominio(jpaRepository.findByClienteId(clienteId));
    }

    @Override
    public void borrar(Long id) {
        jpaRepository.deleteById(id);
    }

    // traduce el Page de Spring a NUESTRA Pagina (el núcleo no ve nada de Spring)
    private Pagina<Proyecto> aPagina(Page<ProyectoEntity> page) {
        return new Pagina<>(aDominio(page.getContent()), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }

    private List<Proyecto> aDominio(List<ProyectoEntity> entities) {
        return entities.stream().map(ProyectoMapper::aDominio).toList();
    }

    @Override
    public boolean existeDeCliente(Long clienteId) {
        return jpaRepository.existsByClienteId(clienteId);
    }
}
