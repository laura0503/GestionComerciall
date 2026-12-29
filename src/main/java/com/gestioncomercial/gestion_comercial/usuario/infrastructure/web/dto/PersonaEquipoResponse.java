package com.gestioncomercial.gestion_comercial.usuario.infrastructure.web.dto;

import com.gestioncomercial.gestion_comercial.usuario.domain.model.Rol;
import com.gestioncomercial.gestion_comercial.usuario.domain.model.Usuario;

// lo justo para elegir a alguien: lo ve también DISENADOR, que no gestiona usuarios
public record PersonaEquipoResponse(String email, Rol rol) {

    public static PersonaEquipoResponse desde(Usuario usuario) {
        return new PersonaEquipoResponse(usuario.getEmail(), usuario.getRol());
    }
}
