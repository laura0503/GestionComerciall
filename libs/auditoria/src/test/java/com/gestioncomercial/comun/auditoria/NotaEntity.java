package com.gestioncomercial.comun.auditoria;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "nota")
class NotaEntity extends EntidadAuditada {

    @Id
    private Long id;

    private String texto;

    protected NotaEntity() {
    }

    NotaEntity(Long id, String texto) {
        this.id = id;
        this.texto = texto;
    }
}
