package com.gestioncomercial.gestion_comercial.oportunidad.infrastructure.persistence;

import com.gestioncomercial.comun.auditoria.EntidadAuditada;
import java.math.BigDecimal;
import java.time.LocalDate;

import com.gestioncomercial.gestion_comercial.contacto.infrastructure.persistence.ContactoEntity;
import com.gestioncomercial.gestion_comercial.oportunidad.domain.model.Fase;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

// la TABLA de oportunidades.
// - empresa: SOLO el id, sin clave foránea (las empresas viven en empresa-service, otra BD)
// - contacto: sigue con @ManyToOne, porque contactos y oportunidades siguen en la misma BD
@Entity
@Table(name = "oportunidad") // el nombre de siempre, para no perder datos
public class OportunidadEntity extends EntidadAuditada { // + quién/cuándo se creó y modificó
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String titulo;

    @Column(precision = 12, scale = 2) // hasta 12 cifras, 2 de ellas decimales
    private BigDecimal importe;

    @Enumerated(EnumType.STRING) // guarda el texto ("PROPUESTA"), no un número
    private Fase fase;

    private LocalDate fechaCierrePrevista;

    // la MISMA columna de siempre (empresa_id), así no se pierden datos.
    // Que la empresa exista lo comprueba OportunidadService preguntando a empresa-service
    @Column(name = "empresa_id", nullable = false)
    private Long empresaId;

    @ManyToOne
    @JoinColumn(name = "contacto_id") // opcional: puede ser null
    private ContactoEntity contacto;

    public OportunidadEntity(Long id, String titulo, BigDecimal importe, Fase fase, LocalDate fechaCierrePrevista,
            Long empresaId, ContactoEntity contacto) {
        this.id = id;
        this.titulo = titulo;
        this.importe = importe;
        this.fase = fase;
        this.fechaCierrePrevista = fechaCierrePrevista;
        this.empresaId = empresaId;
        this.contacto = contacto;
    }

    // JPA necesita un constructor vacío
    public OportunidadEntity() {
    }

    public Long getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public BigDecimal getImporte() {
        return importe;
    }

    public Fase getFase() {
        return fase;
    }

    public LocalDate getFechaCierrePrevista() {
        return fechaCierrePrevista;
    }

    public Long getEmpresaId() {
        return empresaId;
    }

    public ContactoEntity getContacto() {
        return contacto;
    }
}
