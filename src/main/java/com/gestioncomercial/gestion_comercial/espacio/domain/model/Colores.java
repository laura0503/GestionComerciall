package com.gestioncomercial.gestion_comercial.espacio.domain.model;

import java.util.regex.Pattern;

import com.gestioncomercial.gestion_comercial.compartido.CampoNoValidoException;

// los 4 colores de un espacio. Un record: no tiene id y no cambia;
// para cambiar un color se crea otro Colores
public record Colores(String pared, String suelo, String muebles, String detalles) {

    // "#a1b2c3": almohadilla y 6 cifras hexadecimales
    private static final Pattern HEX = Pattern.compile("#[0-9a-fA-F]{6}");

    // constructor compacto: se ejecuta SIEMPRE al crear un Colores
    public Colores {
        comprobar("pared", pared);
        comprobar("suelo", suelo);
        comprobar("muebles", muebles);
        comprobar("detalles", detalles);
    }

    // los de un espacio recién creado, si no eligen otros
    public static Colores porDefecto() {
        return new Colores("#c9cdb4", "#b98d62", "#5f6b45", "#d99a6c");
    }

    private static void comprobar(String campo, String color) {
        if (color == null || !HEX.matcher(color).matches()) {
            throw new CampoNoValidoException(campo, "El color tiene que tener el formato #a1b2c3");
        }
    }
}