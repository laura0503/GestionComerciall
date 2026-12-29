package com.gestioncomercial.gestion_comercial.contacto.infrastructure.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import com.gestioncomercial.gestion_comercial.compartido.Pagina;
import com.gestioncomercial.gestion_comercial.contacto.application.port.out.ContactoRepositoryPort;
import com.gestioncomercial.gestion_comercial.contacto.domain.model.Contacto;

// quien RESPONDE al puerto OUT usando JPA.
// Ya no necesita el repositorio de clientes: el contacto guarda solo el clienteId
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
    public Pagina<Contacto> buscarTodos(int pagina, int tamano, String ordenarPor) {
        // SELECT ... ORDER BY ... LIMIT ... OFFSET ... (+ un COUNT para el total)
        return aPagina(jpaRepository.findAll(PageRequest.of(pagina, tamano, Sort.by(ordenarPor))));
    }

    @Override
    public List<Contacto> buscarPorCliente(Long clienteId) {
        return aDominio(jpaRepository.findByClienteId(clienteId));
    }

    @Override
    public void borrar(Long id) {
        jpaRepository.deleteById(id);
    }

    // traduce el Page de Spring a NUESTRA Pagina (el núcleo no ve nada de Spring)
    private Pagina<Contacto> aPagina(Page<ContactoEntity> page) {
        return new Pagina<>(aDominio(page.getContent()), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }

    private List<Contacto> aDominio(List<ContactoEntity> entities) {
        return entities.stream().map(ContactoMapper::aDominio).toList();
    }

    @Override
    public boolean existeDeCliente(Long clienteId) {
        return jpaRepository.existsByClienteId(clienteId);
    }
}
