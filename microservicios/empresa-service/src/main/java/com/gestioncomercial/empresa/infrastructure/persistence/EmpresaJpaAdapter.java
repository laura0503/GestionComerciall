package com.gestioncomercial.empresa.infrastructure.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import com.gestioncomercial.empresa.application.port.out.EmpresaRepositoryPort;
import com.gestioncomercial.empresa.domain.model.Empresa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import com.gestioncomercial.empresa.domain.model.Pagina;

// quien RESPONDE al puerto OUT usando JPA
@Component
public class EmpresaJpaAdapter implements EmpresaRepositoryPort {

    private final EmpresaJpaRepository jpaRepository;

    public EmpresaJpaAdapter(EmpresaJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Empresa guardar(Empresa empresa) {
        return EmpresaMapper.aDominio(jpaRepository.save(EmpresaMapper.aEntity(empresa)));
    }

    @Override
    public List<Empresa> guardarTodas(List<Empresa> empresas) {
        List<EmpresaEntity> entities = empresas.stream().map(EmpresaMapper::aEntity).toList();
        return aDominio(jpaRepository.saveAll(entities)); // saveAll: todas o ninguna
    }

    @Override
    public Optional<Empresa> buscarPorId(Long id) {
        return jpaRepository.findById(id).map(EmpresaMapper::aDominio);
    }

    @Override
    public Pagina<Empresa> buscarTodas(int pagina, int tamano, String ordenarPor) {
        // PageRequest: "dame la página X, de tamaño Y, ordenada por Z" (lenguaje de
        // Spring)
        Page<EmpresaEntity> resultado = jpaRepository.findAll(
                PageRequest.of(pagina, tamano, Sort.by(ordenarPor)));
        return aPagina(resultado);
    }

    @Override
    public List<Empresa> buscarPorProvincia(String provincia) {
        return aDominio(jpaRepository.findByProvincia(provincia));
    }

    @Override
    public List<Empresa> buscarPorSector(String sector) {
        return aDominio(jpaRepository.findBySector(sector));
    }

    // traduce el Page de Spring a NUESTRA Pagina (el núcleo no ve nada de Spring)
    private Pagina<Empresa> aPagina(Page<EmpresaEntity> page) {
        return new Pagina<>(
                aDominio(page.getContent()), // las entidades de esta página → Empresa
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }

    @Override
    public Pagina<Empresa> buscarConFiltros(String nombre, String sector, String provincia, String estado,
            int pagina, int tamano, String ordenarPor) {
        // las Specifications son cosa de JPA: por eso viven aquí y no en el service
        Specification<EmpresaEntity> spec = EmpresaSpecifications.nombreContiene(nombre)
                .and(EmpresaSpecifications.conSector(sector))
                .and(EmpresaSpecifications.conProvincia(provincia))
                .and(EmpresaSpecifications.conEstado(estado));
        // findAll(filtros, página): WHERE ... ORDER BY ... LIMIT ... OFFSET ...
        return aPagina(jpaRepository.findAll(spec, PageRequest.of(pagina, tamano, Sort.by(ordenarPor))));
    }

    @Override
    public void borrar(Long id) {
        jpaRepository.deleteById(id);
    }

    private List<Empresa> aDominio(List<EmpresaEntity> entities) {
        return entities.stream().map(EmpresaMapper::aDominio).toList();
    }
}
