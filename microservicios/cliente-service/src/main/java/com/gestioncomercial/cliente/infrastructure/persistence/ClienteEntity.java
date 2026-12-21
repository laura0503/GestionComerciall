package com.gestioncomercial.cliente.infrastructure.persistence;

import com.gestioncomercial.comun.auditoria.EntidadAuditada;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// la TABLA de clientes (antes se llamaba Empresa y hacía también de modelo).
// la tabla se renombró de empresas a clientes con Flyway (V3), sin perder datos
@Entity
@Table(name = "clientes")
public class ClienteEntity extends EntidadAuditada { // + quién/cuándo se creó y modificó
    @Id // clave primaria
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nombre, sector, provincia, estado;

    public ClienteEntity(Long id, String nombre, String sector, String provincia, String estado) {
        this.id = id;
        this.nombre = nombre;
        this.sector = sector;
        this.provincia = provincia;
        this.estado = estado;
    }

    // JPA necesita un constructor vacío
    public ClienteEntity() {
    }

    public Long getId() {
        return this.id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getSector() {
        return sector;
    }

    public void setSector(String sector) {
        this.sector = sector;
    }

    public String getProvincia() {
        return provincia;
    }

    public void setProvincia(String provincia) {
        this.provincia = provincia;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }
}
