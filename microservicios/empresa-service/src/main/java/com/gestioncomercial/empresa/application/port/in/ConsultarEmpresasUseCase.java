package com.gestioncomercial.empresa.application.port.in;

import java.util.List;

import com.gestioncomercial.empresa.domain.model.Empresa;
import com.gestioncomercial.empresa.domain.model.Pagina;

// caso de uso: leer empresas (no modifica nada)
public interface ConsultarEmpresasUseCase {
    // una página de empresas: el controller le pasa lo que llega en la URL
    Pagina<Empresa> listar(int pagina, int tamano, String ordenarPor);

    Empresa buscarPorId(Long id);

    List<Empresa> buscarPorProvincia(String provincia);

    List<Empresa> buscarPorSector(String sector);

    Pagina<Empresa> buscar(String nombre, String sector, String provincia, String estado,
            int pagina, int tamano, String ordenarPor);
}
