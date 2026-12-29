package com.gestioncomercial.gestion_comercial.compartido;

// error de negocio: el cliente no existe → 404.
// Antes vivía en el módulo cliente; ahora los clientes están en cliente-service,
// pero contacto y proyecto la siguen lanzando cuando el 8081 responde "no existe"
public class ClienteNoEncontradoException extends RuntimeException {
    public ClienteNoEncontradoException(Long id) {
        super("Cliente no encontrado con id " + id);
    }
}
