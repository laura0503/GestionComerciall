package com.gestioncomercial.gestion_comercial.espacio.infrastructure.persistence;

import com.gestioncomercial.comun.auditoria.EntidadAuditada;
import com.gestioncomercial.gestion_comercial.espacio.domain.model.TipoEspacio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// la TABLA de espacios. El proyecto solo por su id: la clave foránea
// (y el borrado en cascada) los pone la BD, ver V8
@Entity
@Table(name = "espacio")
public class EspacioEntity extends EntidadAuditada {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "proyecto_id", nullable = false)
    private Long proyectoId;

    @Enumerated(EnumType.STRING)
    private TipoEspacio tipo;

    private String nombre;

    // los 4 colores en columnas sueltas; el mapper los junta en un Colores
    private String pared;
    private String suelo;
    private String muebles;
    private String detalles;

    public EspacioEntity(Long id, Long proyectoId, TipoEspacio tipo, String nombre,
            String pared, String suelo, String muebles, String detalles) {
        this.id = id;
        this.proyectoId = proyectoId;
        this.tipo = tipo;
        this.nombre = nombre;
        this.pared = pared;
        this.suelo = suelo;
        this.muebles = muebles;
        this.detalles = detalles;
    }

    // JPA necesita un constructor vacío
    public EspacioEntity() {
    }

    public Long getId() {
        return id;
    }

    public Long getProyectoId() {
        return proyectoId;
    }

    public TipoEspacio getTipo() {
        return tipo;
    }

    public String getNombre() {
        return nombre;
    }

    public String getPared() {
        return pared;
    }

    public String getSuelo() {
        return suelo;
    }

    public String getMuebles() {
        return muebles;
    }

    public String getDetalles() {
        return detalles;
    }
}
