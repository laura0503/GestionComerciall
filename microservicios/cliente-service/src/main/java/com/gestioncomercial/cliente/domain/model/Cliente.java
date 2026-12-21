package com.gestioncomercial.cliente.domain.model;

// modelo de dominio: Java puro, sin JPA ni Spring
public class Cliente {
    private final Long id;
    private String nombre;
    private String telefono; // opcional
    private String email; // opcional
    private String provincia;

    // reconstruir un cliente que ya existe (la usa el mapper al leer de la BD)
    public Cliente(Long id, String nombre, String telefono, String email, String provincia) {
        this.id = id;
        this.nombre = nombre;
        this.telefono = telefono;
        this.email = email;
        this.provincia = provincia;
    }

    // crear un cliente nuevo: valida y nace sin id (lo pondrá la BD)
    public static Cliente nuevo(String nombre, String telefono, String email, String provincia) {
        validar(nombre, provincia);
        return new Cliente(null, nombre, telefono, email, provincia);
    }

    // cambiar los datos de un cliente existente (el id no cambia)
    public void actualizar(String nombre, String telefono, String email, String provincia) {
        validar(nombre, provincia);
        this.nombre = nombre;
        this.telefono = telefono;
        this.email = email;
        this.provincia = provincia;
    }

    // teléfono y email son opcionales: solo se exigen nombre y provincia
    private static void validar(String nombre, String provincia) {
        if (estaVacio(nombre)) {
            throw new IllegalArgumentException("El nombre del cliente es obligatorio");
        }
        if (estaVacio(provincia)) {
            throw new IllegalArgumentException("La provincia del cliente es obligatoria");
        }
    }

    private static boolean estaVacio(String texto) {
        return texto == null || texto.isBlank();
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getTelefono() {
        return telefono;
    }

    public String getEmail() {
        return email;
    }

    public String getProvincia() {
        return provincia;
    }
}
