package com.gestioncomercial.gestion_comercial.contacto.infrastructure.persistence;

import com.gestioncomercial.comun.auditoria.EntidadAuditada;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// la TABLA de contactos (antes se llamaba Contacto y hacía también de modelo).
// El cliente se guarda SOLO como id, sin @ManyToOne ni clave foránea: los clientes viven
// en cliente-service (otra BD), y entre dos bases de datos no puede haber claves foráneas
@Entity
@Table(name = "contacto") // el nombre de siempre, para no perder datos
public class ContactoEntity extends EntidadAuditada { // + quién/cuándo se creó y modificó
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nombre, apellidos, cargo, email, telefono;

    // antes empresas_id: la renombró Flyway (V7) sin perder datos.
    // Que el cliente exista lo comprueba ContactoService preguntando a cliente-service
    @Column(name = "cliente_id", nullable = false)
    private Long clienteId;

    public ContactoEntity(Long id, String nombre, String apellidos, String cargo, String email, String telefono,
            Long clienteId) {
        this.id = id;
        this.nombre = nombre;
        this.apellidos = apellidos;
        this.cargo = cargo;
        this.email = email;
        this.telefono = telefono;
        this.clienteId = clienteId;
    }

    // JPA necesita un constructor vacío
    public ContactoEntity() {
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getApellidos() {
        return apellidos;
    }

    public String getCargo() {
        return cargo;
    }

    public String getEmail() {
        return email;
    }

    public String getTelefono() {
        return telefono;
    }

    public Long getClienteId() {
        return clienteId;
    }
}
