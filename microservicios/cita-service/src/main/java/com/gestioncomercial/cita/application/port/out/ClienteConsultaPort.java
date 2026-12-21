package com.gestioncomercial.cita.application.port.out;

// para registrar una cita hay que comprobar que el cliente existe.
// En vez de usar ClienteRepository directamente (eso nos ataría al otro módulo),
// pedimos solo lo justo: "¿existe este cliente, sí o no?"
public interface ClienteConsultaPort {

    boolean existeCliente(Long clienteId);
}
