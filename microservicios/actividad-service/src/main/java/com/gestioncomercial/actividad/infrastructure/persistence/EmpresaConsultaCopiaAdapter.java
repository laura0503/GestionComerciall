package com.gestioncomercial.actividad.infrastructure.persistence;

import org.springframework.stereotype.Component;

import com.gestioncomercial.actividad.application.port.out.EmpresaConsultaPort;

// responde "¿existe la empresa X?" mirando la COPIA LOCAL (tabla copia_empresas),
// que mantienen al día los eventos de Kafka. Ya NO pregunta a empresa-service por HTTP:
// si empresa-service está caído, se pueden seguir registrando actividades
@Component
public class EmpresaConsultaCopiaAdapter implements EmpresaConsultaPort {

    private final CopiaEmpresaJpaRepository copias;

    public EmpresaConsultaCopiaAdapter(CopiaEmpresaJpaRepository copias) {
        this.copias = copias;
    }

    @Override
    public boolean existeEmpresa(Long empresaId) {
        return copias.existsById(empresaId);
    }
}
