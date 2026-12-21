package com.gestioncomercial.cliente.application.port.in;

import java.util.List;

import com.gestioncomercial.cliente.domain.model.Cliente;

// caso de uso: dar de alta clientes (una o varias)
public interface CrearClienteUseCase {
    Cliente crear(DatosCliente datos);

    List<Cliente> crearLote(List<DatosCliente> lote);
}
