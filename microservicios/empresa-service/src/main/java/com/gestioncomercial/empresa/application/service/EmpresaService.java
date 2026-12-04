package com.gestioncomercial.empresa.application.service;

import java.util.List;
import java.util.Set;

import com.gestioncomercial.empresa.infrastructure.exception.ConflictoException;
import com.gestioncomercial.empresa.application.port.in.ActualizarEmpresaUseCase;
import com.gestioncomercial.empresa.application.port.in.BorrarEmpresaUseCase;
import com.gestioncomercial.empresa.application.port.in.ConsultarEmpresasUseCase;
import com.gestioncomercial.empresa.application.port.in.CrearEmpresaUseCase;
import com.gestioncomercial.empresa.application.port.in.DatosEmpresa;
import com.gestioncomercial.empresa.application.port.out.DatosRelacionadosPort;
import com.gestioncomercial.empresa.application.port.out.EmpresaRepositoryPort;
import com.gestioncomercial.empresa.domain.exception.EmpresaNoEncontradaException;
import com.gestioncomercial.empresa.domain.model.Empresa;
import com.gestioncomercial.empresa.domain.model.Pagina;

// implementa los 4 casos de uso. SIN @Service: el núcleo no conoce Spring
public class EmpresaService implements CrearEmpresaUseCase, ConsultarEmpresasUseCase, ActualizarEmpresaUseCase,
        BorrarEmpresaUseCase {

    private final EmpresaRepositoryPort empresaRepository;
    private final DatosRelacionadosPort datosRelacionados;

    public EmpresaService(EmpresaRepositoryPort empresaRepository, DatosRelacionadosPort datosRelacionados) {
        this.empresaRepository = empresaRepository;
        this.datosRelacionados = datosRelacionados;
    }

    @Override
    public Empresa crear(DatosEmpresa datos) {
        return empresaRepository.guardar(aNueva(datos)); // aNueva valida (400 si falta algo)
    }

    @Override
    public List<Empresa> crearLote(List<DatosEmpresa> lote) {
        if (lote == null || lote.isEmpty()) {
            throw new IllegalArgumentException("La lista de empresas no puede estar vacía");
        }
        // primero se crean (y validan) TODAS; si una falla, salta la excepción y no se
        // guarda ninguna
        List<Empresa> empresas = lote.stream().map(this::aNueva).toList();
        return empresaRepository.guardarTodas(empresas);
    }

    // campos por los que se puede ordenar (si no, la BD daría error 500 con un
    // campo inventado)
    private static final Set<String> CAMPOS_ORDENABLES = Set.of("id", "nombre", "sector", "provincia", "estado");
    private static final int TAMANO_MAXIMO = 100;

    @Override
    public Pagina<Empresa> listar(int pagina, int tamano, String ordenarPor) {
        validarPaginacion(pagina, tamano, ordenarPor); // 400 si algo no cuadra
        return empresaRepository.buscarTodas(pagina, tamano, ordenarPor);
    }

    // reglas de negocio de la paginación: protegen a la BD de peticiones absurdas
    private void validarPaginacion(int pagina, int tamano, String ordenarPor) {
        if (pagina < 0) {
            throw new IllegalArgumentException("La página no puede ser negativa");
        }
        if (tamano < 1 || tamano > TAMANO_MAXIMO) {
            throw new IllegalArgumentException("El tamaño debe estar entre 1 y " + TAMANO_MAXIMO);
        }
        if (!CAMPOS_ORDENABLES.contains(ordenarPor)) {
            throw new IllegalArgumentException("No se puede ordenar por '" + ordenarPor
                    + "'. Campos válidos: " + CAMPOS_ORDENABLES);
        }
    }

    @Override
    public Empresa buscarPorId(Long id) {
        return obtener(id);
    }

    @Override
    public List<Empresa> buscarPorProvincia(String provincia) {
        return empresaRepository.buscarPorProvincia(provincia);
    }

    @Override
    public List<Empresa> buscarPorSector(String sector) {
        return empresaRepository.buscarPorSector(sector);
    }


    @Override
    public Empresa actualizar(Long id, DatosEmpresa datos) {
        Empresa empresa = obtener(id); // 404 si no existe
        empresa.actualizar(datos.nombre(), datos.sector(), datos.provincia(), datos.estado()); // valida
        return empresaRepository.guardar(empresa);
    }

    @Override
    public void borrar(Long id) {
        obtener(id); // 404 si no existe
        // no se borra si tiene datos relacionados → 409
        if (datosRelacionados.tieneContactos(id)) {
            throw new ConflictoException("No se puede borrar la empresa " + id + " porque tiene contactos");
        }
        if (datosRelacionados.tieneOportunidades(id)) {
            throw new ConflictoException("No se puede borrar la empresa " + id + " porque tiene oportunidades");
        }
        if (datosRelacionados.tieneActividades(id)) {
            throw new ConflictoException("No se puede borrar la empresa " + id + " porque tiene actividades");
        }
        empresaRepository.borrar(id);
    }

    @Override
    public Pagina<Empresa> buscar(String nombre, String sector, String provincia, String estado,
            int pagina, int tamano, String ordenarPor) {
        validarPaginacion(pagina, tamano, ordenarPor); // la MISMA validación que listar
        return empresaRepository.buscarConFiltros(nombre, sector, provincia, estado, pagina, tamano, ordenarPor);
    }

    // busca o lanza 404
    private Empresa obtener(Long id) {
        return empresaRepository.buscarPorId(id)
                .orElseThrow(() -> new EmpresaNoEncontradaException(id));
    }

    // DatosEmpresa → Empresa nueva (validada)
    private Empresa aNueva(DatosEmpresa datos) {
        return Empresa.nueva(datos.nombre(), datos.sector(), datos.provincia(), datos.estado());
    }
}
