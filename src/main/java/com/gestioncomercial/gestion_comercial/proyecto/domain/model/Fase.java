package com.gestioncomercial.gestion_comercial.proyecto.domain.model;

// fases de un proyecto de decoración: solo se admiten estos valores
public enum Fase {
    IDEA,      // el cliente ha pedido algo y se está pensando
    DISENO,    // eligiendo colores y muebles, haciendo presupuesto
    COMPRAS,   // pidiendo muebles y materiales
    OBRA,      // montaje en la casa
    ENTREGADO, // terminado
    CANCELADO  // el cliente no siguió adelante
}
