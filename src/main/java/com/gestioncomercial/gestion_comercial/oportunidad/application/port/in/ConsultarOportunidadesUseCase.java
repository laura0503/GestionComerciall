package com.gestioncomercial.gestion_comercial.oportunidad.application.port.in;

import java.util.List;

import com.gestioncomercial.gestion_comercial.compartido.Pagina;
import com.gestioncomercial.gestion_comercial.oportunidad.domain.model.Fase;

// caso de uso: leer oportunidades (no modifica nada)
public interface ConsultarOportunidadesUseCase {
    // una página de oportunidades; fase null → de todas las fases
    Pagina<OportunidadDetalle> listar(Fase fase, int pagina, int tamano, String ordenarPor);

    OportunidadDetalle buscarPorId(Long id);

    List<OportunidadDetalle> listarPorEmpresa(Long empresaId);
}
