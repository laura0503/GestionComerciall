package com.gestioncomercial.cliente.infrastructure.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import com.gestioncomercial.cliente.application.port.out.ClienteRepositoryPort;
import com.gestioncomercial.cliente.domain.model.Cliente;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import com.gestioncomercial.cliente.domain.model.Pagina;

// quien RESPONDE al puerto OUT usando JPA
@Component
public class ClienteJpaAdapter implements ClienteRepositoryPort {

    private final ClienteJpaRepository jpaRepository;

    public ClienteJpaAdapter(ClienteJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Cliente guardar(Cliente cliente) {
        return ClienteMapper.aDominio(jpaRepository.save(ClienteMapper.aEntity(cliente)));
    }

    @Override
    public List<Cliente> guardarTodos(List<Cliente> clientes) {
        List<ClienteEntity> entities = clientes.stream().map(ClienteMapper::aEntity).toList();
        return aDominio(jpaRepository.saveAll(entities)); // saveAll: todas o ninguna
    }

    @Override
    public Optional<Cliente> buscarPorId(Long id) {
        return jpaRepository.findById(id).map(ClienteMapper::aDominio);
    }

    @Override
    public Pagina<Cliente> buscarTodos(int pagina, int tamano, String ordenarPor) {
        // PageRequest: "dame la página X, de tamaño Y, ordenada por Z" (lenguaje de
        // Spring)
        Page<ClienteEntity> resultado = jpaRepository.findAll(
                PageRequest.of(pagina, tamano, Sort.by(ordenarPor)));
        return aPagina(resultado);
    }

    // traduce el Page de Spring a NUESTRA Pagina (el núcleo no ve nada de Spring)
    private Pagina<Cliente> aPagina(Page<ClienteEntity> page) {
        return new Pagina<>(
                aDominio(page.getContent()), // las entidades de esta página → Cliente
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }

    @Override
    public Pagina<Cliente> buscarConFiltros(String nombre, String sector, String provincia, String estado,
            int pagina, int tamano, String ordenarPor) {
        // las Specifications son cosa de JPA: por eso viven aquí y no en el service
        Specification<ClienteEntity> spec = ClienteSpecifications.nombreContiene(nombre)
                .and(ClienteSpecifications.conSector(sector))
                .and(ClienteSpecifications.conProvincia(provincia))
                .and(ClienteSpecifications.conEstado(estado));
        // findAll(filtros, página): WHERE ... ORDER BY ... LIMIT ... OFFSET ...
        return aPagina(jpaRepository.findAll(spec, PageRequest.of(pagina, tamano, Sort.by(ordenarPor))));
    }

    @Override
    public void borrar(Long id) {
        jpaRepository.deleteById(id);
    }

    private List<Cliente> aDominio(List<ClienteEntity> entities) {
        return entities.stream().map(ClienteMapper::aDominio).toList();
    }
}
