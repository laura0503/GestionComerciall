package com.gestioncomercial.gestion_comercial.proyecto.application.port.out;

// lo que proyecto necesita de su PRIMER espacio para pintar el pósit: qué es y sus colores.
// El tipo va como texto ("SALON"): así proyecto no depende de las clases de espacio
public record EspacioPrincipal(String tipo, String pared, String suelo, String muebles, String detalles) {
}
