package com.gestioncomercial.gestion_comercial.oportunidad.application.port.out;

import java.util.List;
import java.util.Optional;

import com.gestioncomercial.gestion_comercial.compartido.Pagina;
import com.gestioncomercial.gestion_comercial.oportunidad.domain.model.Fase;
import com.gestioncomercial.gestion_comercial.oportunidad.domain.model.Oportunidad;

// lo que el núcleo necesita para guardar/leer oportunidades
public interface OportunidadRepositoryPort {
    Oportunidad guardar(Oportunidad oportunidad);

    Optional<Oportunidad> buscarPorId(Long id);

    // una PÁGINA de oportunidades (no todas): página 0 = la primera
    Pagina<Oportunidad> buscarTodas(int pagina, int tamano, String ordenarPor);

    Pagina<Oportunidad> buscarPorFase(Fase fase, int pagina, int tamano, String ordenarPor);

    List<Oportunidad> buscarPorEmpresa(Long empresaId);

    void borrar(Long id);
}
