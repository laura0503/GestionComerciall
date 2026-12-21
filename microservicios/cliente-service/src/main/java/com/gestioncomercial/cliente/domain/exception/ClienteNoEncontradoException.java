package com.gestioncomercial.cliente.domain.exception;

// error de negocio: el cliente no existe → 404
public class ClienteNoEncontradoException extends RuntimeException {
    public ClienteNoEncontradoException(Long id) {
        super("Cliente no encontrado con id " + id);
    }
}
