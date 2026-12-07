package com.gestioncomercial.gestion_comercial.usuario.domain.exception;

// el usuario existe y la contraseña es correcta, pero un ADMIN lo ha desactivado → 403
public class UsuarioDesactivadoException extends RuntimeException {

    public UsuarioDesactivadoException() {
        super("El usuario está desactivado. Habla con un administrador");
    }
}
