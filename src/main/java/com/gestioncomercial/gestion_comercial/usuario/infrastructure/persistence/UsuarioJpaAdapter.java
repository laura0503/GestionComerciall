package com.gestioncomercial.gestion_comercial.usuario.infrastructure.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import com.gestioncomercial.gestion_comercial.compartido.Pagina;

import com.gestioncomercial.gestion_comercial.usuario.application.port.out.UsuarioRepositoryPort;
import com.gestioncomercial.gestion_comercial.usuario.domain.model.Usuario;

// quien RESPONDE al puerto OUT de usuarios
@Component
public class UsuarioJpaAdapter implements UsuarioRepositoryPort {

    private final UsuarioJpaRepository jpaRepository;

    public UsuarioJpaAdapter(UsuarioJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Usuario guardar(Usuario usuario) {
        // dominio → entity → BD → entity (ya con id) → dominio
        UsuarioEntity guardado = jpaRepository.save(UsuarioMapper.aEntity(usuario));
        return UsuarioMapper.aDominio(guardado);
    }

    @Override
    public Optional<Usuario> buscarPorEmail(String email) {
        return jpaRepository.findByEmail(email).map(UsuarioMapper::aDominio);
    }

    @Override
    public boolean existePorEmail(String email) {
        return jpaRepository.existsByEmail(email);
    }

    @Override
    public Optional<Usuario> buscarPorId(Long id) {
        return jpaRepository.findById(id).map(UsuarioMapper::aDominio);
    }

    @Override
    public List<Usuario> buscarActivos() {
        return jpaRepository.findByActivoTrueOrderByEmail().stream().map(UsuarioMapper::aDominio).toList();
    }

    @Override
    public Pagina<Usuario> buscarTodos(int pagina, int tamano, String ordenarPor) {
        Page<UsuarioEntity> page = jpaRepository.findAll(PageRequest.of(pagina, tamano, Sort.by(ordenarPor)));
        // Page de Spring → NUESTRA Pagina (el núcleo no ve nada de Spring)
        return new Pagina<>(page.getContent().stream().map(UsuarioMapper::aDominio).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
