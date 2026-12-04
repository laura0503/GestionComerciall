package com.gestioncomercial.empresa.application.port.in;

import com.gestioncomercial.empresa.domain.model.Empresa;
import com.gestioncomercial.empresa.domain.model.Pagina;

// caso de uso: leer empresas (no modifica nada)
public interface ConsultarEmpresasUseCase {
    // una página de empresas: el controller le pasa lo que llega en la URL
    Pagina<Empresa> listar(int pagina, int tamano, String ordenarPor);

    Empresa buscarPorId(Long id);

    // filtros opcionales (provincia, sector...) + paginación. Sustituye a los
    // antiguos /provincia/{p} y /sector/{s}, que no estaban paginados
    Pagina<Empresa> buscar(String nombre, String sector, String provincia, String estado,
            int pagina, int tamano, String ordenarPor);
}
