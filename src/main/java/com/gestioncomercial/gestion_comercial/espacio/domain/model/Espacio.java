package com.gestioncomercial.gestion_comercial.espacio.domain.model;

import com.gestioncomercial.gestion_comercial.compartido.CampoNoValidoException;

// una parte del proyecto que se decora: el salón, un dormitorio, el local entero...
// El proyecto solo por su id, como el cliente en Proyecto
public class Espacio {
    private final Long id;
    private final Long proyectoId; // un espacio no se cambia de proyecto
    private TipoEspacio tipo;
    private String nombre; // opcional: "Dormitorio de los niños"
    private Colores colores;

    // reconstruir uno que ya existe (lo usa el mapper)
    public Espacio(Long id, Long proyectoId, TipoEspacio tipo, String nombre, Colores colores) {
        this.id = id;
        this.proyectoId = proyectoId;
        this.tipo = tipo;
        this.nombre = nombre;
        this.colores = colores;
    }

    // crear uno nuevo: si no traen colores, los de por defecto
    public static Espacio nuevo(Long proyectoId, TipoEspacio tipo, String nombre, Colores colores) {
        if (proyectoId == null) {
            throw new IllegalArgumentException("El proyecto del espacio es obligatorio");
        }
        validar(tipo);
        return new Espacio(null, proyectoId, tipo, limpiar(nombre),
                colores != null ? colores : Colores.porDefecto());
    }

    // cambiar tipo, nombre o colores. Si no traen colores, se quedan los que tenía
    public void actualizar(TipoEspacio tipo, String nombre, Colores colores) {
        validar(tipo);
        this.tipo = tipo;
        this.nombre = limpiar(nombre);
        if (colores != null) {
            this.colores = colores;
        }
    }

    private static void validar(TipoEspacio tipo) {
        if (tipo == null) {
            throw new CampoNoValidoException("tipo", "El tipo de espacio es obligatorio");
        }
    }

    // "   " o null → null: un nombre en blanco es lo mismo que no tener nombre
    private static String limpiar(String nombre) {
        return nombre == null || nombre.isBlank() ? null : nombre.strip();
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

    public Colores getColores() {
        return colores;
    }
}