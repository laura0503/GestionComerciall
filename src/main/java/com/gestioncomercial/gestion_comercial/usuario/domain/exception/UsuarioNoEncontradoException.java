package com.gestioncomercial.gestion_comercial.usuario.domain.exception;

// no existe un usuario con ese id → 404
public class UsuarioNoEncontradoException extends RuntimeException {

    public UsuarioNoEncontradoException(Long id) {
        super("Usuario no encontrado con id " + id);
    }
}
