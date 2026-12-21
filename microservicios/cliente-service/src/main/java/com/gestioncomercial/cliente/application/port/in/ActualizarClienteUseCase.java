package com.gestioncomercial.cliente.application.port.in;

import com.gestioncomercial.cliente.domain.model.Cliente;

// caso de uso: cambiar los datos de un cliente
public interface ActualizarClienteUseCase {
    Cliente actualizar(Long id, DatosCliente datos);
}
