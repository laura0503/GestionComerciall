package com.gestioncomercial.gestion_comercial.contacto.infrastructure.http;

// el JSON que devuelve empresa-service en GET /api/empresas/{id}.
// "Remota" porque es una empresa que vive en OTRO servicio
public record EmpresaRemota(Long id, String nombre, String sector, String provincia, String estado) {
}