package com.gestioncomercial.gestion_comercial.proyecto.application.port.out;

// lo poco que el módulo Proyecto necesita saber de un contacto
public record ContactoResumen(Long id, String nombre, Long clienteId) {

    // ¿es de este cliente?
    public boolean perteneceA(Long otraClienteId) {
        return clienteId.equals(otraClienteId);
    }
}
