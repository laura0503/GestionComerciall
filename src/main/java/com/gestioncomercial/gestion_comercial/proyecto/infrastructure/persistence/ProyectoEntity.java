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
// - cliente: SOLO el id, sin clave foránea (los clientes viven en cliente-service, otra BD)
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

    // la MISMA columna de siempre (cliente_id), así no se pierden datos.
    // Que el cliente exista lo comprueba ProyectoService preguntando a cliente-service
    @Column(name = "cliente_id", nullable = false)
    private Long clienteId;

    @ManyToOne
    @JoinColumn(name = "contacto_id") // opcional: puede ser null
    private ContactoEntity contacto;

    public ProyectoEntity(Long id, String titulo, BigDecimal presupuesto, Fase fase, LocalDate fechaEntrega,
            Long clienteId, ContactoEntity contacto) {
        this.id = id;
        this.titulo = titulo;
        this.presupuesto = presupuesto;
        this.fase = fase;
        this.fechaEntrega = fechaEntrega;
        this.clienteId = clienteId;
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

    public Long getClienteId() {
        return clienteId;
    }

    public ContactoEntity getContacto() {
        return contacto;
    }
}
