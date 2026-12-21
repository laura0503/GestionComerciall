package com.gestioncomercial.gestion_comercial.contacto.domain.model;

// modelo de dominio: Java puro. El cliente se guarda solo por su id (sin @ManyToOne)
public class Contacto {
    private final Long id;
    private String nombre;
    private String apellidos;
    private String cargo;
    private String email;
    private String telefono;
    private Long clienteId;

    // reconstruir un contacto que ya existe (lo usa el mapper al leer de la BD)
    public Contacto(Long id, String nombre, String apellidos, String cargo, String email, String telefono,
            Long clienteId) {
        this.id = id;
        this.nombre = nombre;
        this.apellidos = apellidos;
        this.cargo = cargo;
        this.email = email;
        this.telefono = telefono;
        this.clienteId = clienteId;
    }

    // crear un contacto nuevo: valida y nace sin id
    public static Contacto nuevo(String nombre, String apellidos, String cargo, String email, String telefono,
            Long clienteId) {
        validar(nombre, email, clienteId);
        return new Contacto(null, nombre, apellidos, cargo, email, telefono, clienteId);
    }

    // cambiar los datos (también puede cambiar de cliente)
    public void actualizar(String nombre, String apellidos, String cargo, String email, String telefono,
            Long clienteId) {
        validar(nombre, email, clienteId);
        this.nombre = nombre;
        this.apellidos = apellidos;
        this.cargo = cargo;
        this.email = email;
        this.telefono = telefono;
        this.clienteId = clienteId;
    }

    private static void validar(String nombre, String email, Long clienteId) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del contacto es obligatorio");
        }
        if (clienteId == null) {
            throw new IllegalArgumentException("El cliente del contacto es obligatorio");
        }
        if (email != null && !email.contains("@")) {
            throw new IllegalArgumentException("El email del contacto no es válido");
        }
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
