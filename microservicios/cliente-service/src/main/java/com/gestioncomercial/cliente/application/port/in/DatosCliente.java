package com.gestioncomercial.cliente.application.port.in;

// los datos que llegan para crear o actualizar un cliente (sin id)
public record DatosCliente(String nombre, String telefono, String email, String provincia) {
}
