package com.gestioncomercial.gestion_comercial.oportunidad.infrastructure.http;

// el JSON que devuelve empresa-service en GET /api/empresas/{id}.
// Cada módulo tiene SU copia (no se comparte con contacto): así, cuando oportunidad
// sea su propio microservicio, se lo podrá llevar sin depender de nadie
public record EmpresaRemota(Long id, String nombre, String sector, String provincia, String estado) {
}
