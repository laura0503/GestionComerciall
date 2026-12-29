package com.gestioncomercial.gestion_comercial.usuario.application.port.out;

import java.util.List;
import java.util.Optional;

import com.gestioncomercial.gestion_comercial.compartido.Pagina;

import com.gestioncomercial.gestion_comercial.usuario.domain.model.Usuario;

public interface UsuarioRepositoryPort {
    Usuario guardar(Usuario usuario);

    Optional<Usuario> buscarPorEmail(String email);

    boolean existePorEmail(String email);

    Optional<Usuario> buscarPorId(Long id);

    // una PÁGINA de usuarios (para el listado de administración)
    Pagina<Usuario> buscarTodos(int pagina, int tamano, String ordenarPor);

    List<Usuario> buscarActivos(); // por orden de email
}
