package com.gestioncomercial.cliente.infrastructure.config;

import com.gestioncomercial.cliente.application.port.out.EventosClientePort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.gestioncomercial.cliente.application.port.out.DatosRelacionadosPort;
import com.gestioncomercial.cliente.application.port.out.ClienteRepositoryPort;
import com.gestioncomercial.cliente.application.port.out.EventosClientePort;
import com.gestioncomercial.cliente.application.service.ClienteService;

// enchufa el núcleo de Cliente con sus adaptadores
@Configuration
public class ClienteConfig {

    @Bean
    public ClienteService clienteService(ClienteRepositoryPort clienteRepository,
            DatosRelacionadosPort datosRelacionados, EventosClientePort eventos) {
        return new ClienteService(clienteRepository, datosRelacionados, eventos);
    }
}
