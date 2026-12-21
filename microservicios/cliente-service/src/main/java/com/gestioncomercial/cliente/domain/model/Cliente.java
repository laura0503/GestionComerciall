package com.gestioncomercial.cliente.domain.model;

// modelo de dominio: Java puro, sin JPA ni Spring
public class Cliente {
    private final Long id;
    private String nombre;
    private String sector;
    private String provincia;
    private String estado;

    // reconstruir un cliente que ya existe (la usa el mapper al leer de la BD)
    public Cliente(Long id, String nombre, String sector, String provincia, String estado) {
        this.id = id;
        this.nombre = nombre;
        this.sector = sector;
        this.provincia = provincia;
        this.estado = estado;
    }

    // crear un cliente nuevo: valida y nace sin id (lo pondrá la BD)
    public static Cliente nuevo(String nombre, String sector, String provincia, String estado) {
        validar(nombre, sector, provincia, estado);
        return new Cliente(null, nombre, sector, provincia, estado);
    }

    // cambiar los datos de un cliente existente (el id no cambia)
    public void actualizar(String nombre, String sector, String provincia, String estado) {
        validar(nombre, sector, provincia, estado);
        this.nombre = nombre;
        this.sector = sector;
        this.provincia = provincia;
        this.estado = estado;
    }

    // las mismas reglas que tenía ClienteService, ahora en el dominio
    private static void validar(String nombre, String sector, String provincia, String estado) {
        if (estaVacio(nombre)) {
            throw new IllegalArgumentException("El nombre del cliente es obligatorio");
        }
        if (estaVacio(sector)) {
            throw new IllegalArgumentException("El sector del cliente es obligatorio");
        }
        if (estaVacio(provincia)) {
            throw new IllegalArgumentException("La provincia del cliente es obligatoria");
        }
        if (estaVacio(estado)) {
            throw new IllegalArgumentException("El estado del cliente es obligatorio");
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

    public String getSector() {
        return sector;
    }

    public String getProvincia() {
        return provincia;
    }

    public String getEstado() {
        return estado;
    }
}
