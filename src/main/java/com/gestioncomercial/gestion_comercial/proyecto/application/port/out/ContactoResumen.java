package com.gestioncomercial.gestion_comercial.proyecto.application.port.out;

// lo poco que el módulo Proyecto necesita saber de un contacto
public record ContactoResumen(Long id, String nombre, Long empresaId) {

    // ¿es de esta empresa?
    public boolean perteneceA(Long otraEmpresaId) {
        return empresaId.equals(otraEmpresaId);
    }
}
