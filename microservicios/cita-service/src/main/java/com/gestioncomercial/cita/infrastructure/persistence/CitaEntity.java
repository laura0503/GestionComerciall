package com.gestioncomercial.cita.infrastructure.persistence;

import com.gestioncomercial.comun.auditoria.EntidadAuditada;
import java.time.LocalDateTime;

import com.gestioncomercial.cita.domain.model.TipoCita;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// la TABLA de la BD. Aquí sí hay anotaciones JPA (estamos fuera del núcleo)
@Entity
@Table(name = "citas")
public class CitaEntity extends EntidadAuditada { // + quién/cuándo se creó y modificó
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING) // guarda "LLAMADA", no 0
    @Column(nullable = false)
    private TipoCita tipo;

    @Column(nullable = false)
    private String asunto;

    private String descripcion;

    @Column(nullable = false)
    private LocalDateTime fecha;

    private boolean completada;

    // solo el id, sin @ManyToOne: el módulo no se ata a la entidad Clientes
    @Column(name = "cliente_id", nullable = false)
    private Long clienteId;

    private String responsable; // email de quien va (el usuario vive en el monolito)

    // JPA necesita un constructor vacío
    protected CitaEntity() {
    }

    public CitaEntity(Long id, TipoCita tipo, String asunto, String descripcion, LocalDateTime fecha,
            boolean completada, Long clienteId, String responsable) {
        this.id = id;
        this.tipo = tipo;
        this.asunto = asunto;
        this.descripcion = descripcion;
        this.fecha = fecha;
        this.completada = completada;
        this.clienteId = clienteId;
        this.responsable = responsable;
    }

    public Long getId() {
        return id;
    }

    public TipoCita getTipo() {
        return tipo;
    }

    public String getAsunto() {
        return asunto;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public boolean isCompletada() {
        return completada;
    }

    public Long getClienteId() {
        return clienteId;
    }

    public String getResponsable() {
        return responsable;
    }
}
