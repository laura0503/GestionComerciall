package com.gestioncomercial.empresa.application.port.out;

import java.util.List;
import java.util.Optional;

import com.gestioncomercial.empresa.domain.model.Empresa;
import com.gestioncomercial.empresa.domain.model.Pagina;

// lo que el núcleo necesita para guardar/leer empresas (no sabe que existe JPA)
public interface EmpresaRepositoryPort {
    Empresa guardar(Empresa empresa);

    List<Empresa> guardarTodas(List<Empresa> empresas);

    Optional<Empresa> buscarPorId(Long id);

    // una PÁGINA de empresas (no todas): página 0 = la primera
    Pagina<Empresa> buscarTodas(int pagina, int tamano, String ordenarPor);

    List<Empresa> buscarPorProvincia(String provincia);

    List<Empresa> buscarPorSector(String sector);

    Pagina<Empresa> buscarConFiltros(String nombre, String sector, String provincia, String estado,
            int pagina, int tamano, String ordenarPor);

    void borrar(Long id);
}
