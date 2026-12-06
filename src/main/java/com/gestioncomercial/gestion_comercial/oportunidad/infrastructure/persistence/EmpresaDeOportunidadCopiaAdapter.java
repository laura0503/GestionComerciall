package com.gestioncomercial.gestion_comercial.oportunidad.infrastructure.persistence;

import java.util.Optional;

import org.springframework.stereotype.Component;

import com.gestioncomercial.gestion_comercial.copiaempresa.infrastructure.persistence.CopiaEmpresaEntity;
import com.gestioncomercial.gestion_comercial.copiaempresa.infrastructure.persistence.CopiaEmpresaJpaRepository;
import com.gestioncomercial.gestion_comercial.oportunidad.application.port.out.EmpresaDeOportunidadPort;

// responde "¿cómo se llama la empresa X?" mirando la COPIA LOCAL (tabla copia_empresas),
// que mantienen al día los eventos de Kafka. Ya NO pregunta a empresa-service por HTTP:
// si empresa-service está caído, las oportunidades siguen funcionando
@Component
public class EmpresaDeOportunidadCopiaAdapter implements EmpresaDeOportunidadPort {

    private final CopiaEmpresaJpaRepository copias;

    public EmpresaDeOportunidadCopiaAdapter(CopiaEmpresaJpaRepository copias) {
        this.copias = copias;
    }

    @Override
    public Optional<String> buscarNombre(Long empresaId) {
        // no está en la copia → Optional vacío → el servicio responde 404 (igual que
        // antes)
        return copias.findById(empresaId).map(CopiaEmpresaEntity::getNombre);
    }
}
