package com.gestioncomercial.gestion_comercial.copiaempresa.infrastructure.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// una fila de la copia local de empresas (la rellenan los eventos de Kafka)
@Entity
@Table(name = "copia_empresas")
public class CopiaEmpresaEntity {

    // SIN @GeneratedValue: el id lo pone empresa-service, aquí se copia tal cual
    @Id
    private Long id;
    private String nombre;

    public CopiaEmpresaEntity(Long id, String nombre) {
        this.id = id;
        this.nombre = nombre;
    }

    // JPA necesita un constructor vacío
    protected CopiaEmpresaEntity() {
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }
}