package com.gestioncomercial.gestion_comercial.copiacliente.infrastructure.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// una fila de la copia local de clientes (la rellenan los eventos de Kafka)
@Entity
@Table(name = "copia_clientes")
public class CopiaClienteEntity {

    // SIN @GeneratedValue: el id lo pone cliente-service, aquí se copia tal cual
    @Id
    private Long id;
    private String nombre;

    public CopiaClienteEntity(Long id, String nombre) {
        this.id = id;
        this.nombre = nombre;
    }

    // JPA necesita un constructor vacío
    protected CopiaClienteEntity() {
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }
}