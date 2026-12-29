package com.gestioncomercial.gestion_comercial.usuario.application.port.in;

import java.util.List;

import com.gestioncomercial.gestion_comercial.usuario.domain.model.Usuario;

// caso de uso: con quién se puede contar (para asignar citas). Solo usuarios activos
public interface ConsultarEquipoUseCase {
    List<Usuario> listarActivos();
}
