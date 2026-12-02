package com.gestioncomercial.gestion_comercial.exception;

// error de negocio: la empresa no existe → 404.
// Antes vivía en el módulo empresa; ahora las empresas están en empresa-service,
// pero contacto y oportunidad la siguen lanzando cuando el 8081 responde "no existe"
public class EmpresaNoEncontradaException extends RuntimeException {
    public EmpresaNoEncontradaException(Long id) {
        super("Empresa no encontrada con id " + id);
    }
}
