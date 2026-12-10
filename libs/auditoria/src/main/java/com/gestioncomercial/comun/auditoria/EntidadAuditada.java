package com.gestioncomercial.comun.auditoria;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

// Quién creó/modificó la fila y cuándo. Spring Data rellena los campos al guardar.
// Las columnas las crea cada servicio con su migración de Flyway.
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class EntidadAuditada {

    // updatable = false para no perder el creador al actualizar
    // (los adaptadores guardan una entidad nueva creada desde el dominio)
    @CreatedBy
    @Column(name = "creado_por", updatable = false)
    private String creadoPor;

    @CreatedDate
    @Column(name = "creado_en", updatable = false)
    private Instant creadoEn;

    @LastModifiedBy
    @Column(name = "modificado_por")
    private String modificadoPor;

    @LastModifiedDate
    @Column(name = "modificado_en")
    private Instant modificadoEn;

    public String getCreadoPor() {
        return creadoPor;
    }

    public Instant getCreadoEn() {
        return creadoEn;
    }

    public String getModificadoPor() {
        return modificadoPor;
    }

    public Instant getModificadoEn() {
        return modificadoEn;
    }
}
