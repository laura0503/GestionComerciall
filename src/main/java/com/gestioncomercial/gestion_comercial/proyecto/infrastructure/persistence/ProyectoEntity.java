package com.gestioncomercial.gestion_comercial.proyecto.infrastructure.persistence;

import com.gestioncomercial.comun.auditoria.EntidadAuditada;
import java.math.BigDecimal;
import java.time.LocalDate;

import com.gestioncomercial.gestion_comercial.contacto.infrastructure.persistence.ContactoEntity;
import com.gestioncomercial.gestion_comercial.proyecto.domain.model.Fase;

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

// la TABLA de proyectos.
// - empresa: SOLO el id, sin clave foránea (las empresas viven en empresa-service, otra BD)
// - contacto: sigue con @ManyToOne, porque contactos y proyectos siguen en la misma BD
@Entity
@Table(name = "proyecto")
public class ProyectoEntity extends EntidadAuditada { // + quién/cuándo se creó y modificó
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String titulo;

    @Column(precision = 12, scale = 2) // hasta 12 cifras, 2 de ellas decimales
    private BigDecimal presupuesto;

    @Enumerated(EnumType.STRING) // guarda el texto ("DISENO"), no un número
    private Fase fase;

    private LocalDate fechaEntrega;

    // la MISMA columna de siempre (empresa_id), así no se pierden datos.
    // Que la empresa exista lo comprueba ProyectoService preguntando a empresa-service
    @Column(name = "empresa_id", nullable = false)
    private Long empresaId;

    @ManyToOne
    @JoinColumn(name = "contacto_id") // opcional: puede ser null
    private ContactoEntity contacto;

    public ProyectoEntity(Long id, String titulo, BigDecimal presupuesto, Fase fase, LocalDate fechaEntrega,
            Long empresaId, ContactoEntity contacto) {
        this.id = id;
        this.titulo = titulo;
        this.presupuesto = presupuesto;
        this.fase = fase;
        this.fechaEntrega = fechaEntrega;
        this.empresaId = empresaId;
        this.contacto = contacto;
    }

    // JPA necesita un constructor vacío
    public ProyectoEntity() {
    }

    public Long getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public BigDecimal getImporte() {
        return presupuesto;
    }

    public Fase getFase() {
        return fase;
    }

    public LocalDate getFechaEntrega() {
        return fechaEntrega;
    }

    public Long getEmpresaId() {
        return empresaId;
    }

    public ContactoEntity getContacto() {
        return contacto;
    }
}
