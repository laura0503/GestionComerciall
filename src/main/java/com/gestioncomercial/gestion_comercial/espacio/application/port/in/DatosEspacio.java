package com.gestioncomercial.gestion_comercial.espacio.application.port.in;

import com.gestioncomercial.gestion_comercial.espacio.domain.model.Colores;
import com.gestioncomercial.gestion_comercial.espacio.domain.model.TipoEspacio;

// datos para crear o cambiar un espacio. colores puede venir null (= los de por defecto / no cambiar)
public record DatosEspacio(TipoEspacio tipo, String nombre, Colores colores) {
}