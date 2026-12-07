package com.gestioncomercial.empresa.infrastructure.config;

import com.gestioncomercial.empresa.application.port.out.EventosEmpresaPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.gestioncomercial.empresa.application.port.out.DatosRelacionadosPort;
import com.gestioncomercial.empresa.application.port.out.EmpresaRepositoryPort;
import com.gestioncomercial.empresa.application.port.out.EventosEmpresaPort;
import com.gestioncomercial.empresa.application.service.EmpresaService;

// enchufa el núcleo de Empresa con sus adaptadores
@Configuration
public class EmpresaConfig {

    @Bean
    public EmpresaService empresaService(EmpresaRepositoryPort empresaRepository,
            DatosRelacionadosPort datosRelacionados, EventosEmpresaPort eventos) {
        return new EmpresaService(empresaRepository, datosRelacionados, eventos);
    }
}
