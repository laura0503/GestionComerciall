package com.gestioncomercial.gestion_comercial.usuario.domain.exception;

// el refresh token no existe, ya se usó o ha caducado → 401 (hay que volver a hacer login)
public class SesionNoValidaException extends RuntimeException {

    public SesionNoValidaException() {
        super("La sesión ha caducado o no es válida. Vuelve a hacer login");
    }
}
