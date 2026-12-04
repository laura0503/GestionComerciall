package com.gestioncomercial.gestion_comercial.oportunidad.infrastructure.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import com.gestioncomercial.gestion_comercial.compartido.Pagina;
import com.gestioncomercial.gestion_comercial.contacto.infrastructure.persistence.ContactoEntity;
import com.gestioncomercial.gestion_comercial.contacto.infrastructure.persistence.ContactoJpaRepository;
import com.gestioncomercial.gestion_comercial.oportunidad.application.port.out.OportunidadRepositoryPort;
import com.gestioncomercial.gestion_comercial.oportunidad.domain.model.Fase;
import com.gestioncomercial.gestion_comercial.oportunidad.domain.model.Oportunidad;

// quien RESPONDE al puerto OUT usando JPA
@Component
public class OportunidadJpaAdapter implements OportunidadRepositoryPort {

    private final OportunidadJpaRepository jpaRepository;
    private final ContactoJpaRepository contactoJpaRepository;

    public OportunidadJpaAdapter(OportunidadJpaRepository jpaRepository,
            ContactoJpaRepository contactoJpaRepository) {
        this.jpaRepository = jpaRepository;
        this.contactoJpaRepository = contactoJpaRepository;
    }

    @Override
    public Oportunidad guardar(Oportunidad oportunidad) {
        // referencia (sin SELECT) para rellenar la clave foránea del contacto.
        // La empresa ya no la necesita: se guarda solo su id
        ContactoEntity contacto = oportunidad.getContactoId() != null
                ? contactoJpaRepository.getReferenceById(oportunidad.getContactoId())
                : null;
        OportunidadEntity guardada = jpaRepository.save(OportunidadMapper.aEntity(oportunidad, contacto));
        return OportunidadMapper.aDominio(guardada);
    }

    @Override
    public Optional<Oportunidad> buscarPorId(Long id) {
        return jpaRepository.findById(id).map(OportunidadMapper::aDominio);
    }

    @Override
    public Pagina<Oportunidad> buscarTodas(int pagina, int tamano, String ordenarPor) {
        return aPagina(jpaRepository.findAll(PageRequest.of(pagina, tamano, Sort.by(ordenarPor))));
    }

    @Override
    public Pagina<Oportunidad> buscarPorFase(Fase fase, int pagina, int tamano, String ordenarPor) {
        return aPagina(jpaRepository.findByFase(fase, PageRequest.of(pagina, tamano, Sort.by(ordenarPor))));
    }

    @Override
    public List<Oportunidad> buscarPorEmpresa(Long empresaId) {
        return aDominio(jpaRepository.findByEmpresaId(empresaId));
    }

    @Override
    public void borrar(Long id) {
        jpaRepository.deleteById(id);
    }

    // traduce el Page de Spring a NUESTRA Pagina (el núcleo no ve nada de Spring)
    private Pagina<Oportunidad> aPagina(Page<OportunidadEntity> page) {
        return new Pagina<>(aDominio(page.getContent()), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }

    private List<Oportunidad> aDominio(List<OportunidadEntity> entities) {
        return entities.stream().map(OportunidadMapper::aDominio).toList();
    }
}
