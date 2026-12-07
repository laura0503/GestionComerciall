package com.gestioncomercial.empresa.application.service;

import java.util.List;
import java.util.Set;

import com.gestioncomercial.empresa.application.port.in.ActualizarEmpresaUseCase;
import com.gestioncomercial.empresa.application.port.in.BorrarEmpresaUseCase;
import com.gestioncomercial.empresa.application.port.in.ConsultarEmpresasUseCase;
import com.gestioncomercial.empresa.application.port.in.CrearEmpresaUseCase;
import com.gestioncomercial.empresa.application.port.in.DatosEmpresa;
import com.gestioncomercial.empresa.application.port.in.RepublicarEmpresasUseCase;
import com.gestioncomercial.empresa.application.port.out.DatosRelacionadosPort;
import com.gestioncomercial.empresa.application.port.out.EmpresaRepositoryPort;
import com.gestioncomercial.empresa.application.port.out.EventosEmpresaPort;
import com.gestioncomercial.empresa.domain.exception.ConflictoException;
import com.gestioncomercial.empresa.domain.exception.EmpresaNoEncontradaException;
import com.gestioncomercial.empresa.domain.model.Empresa;
import com.gestioncomercial.empresa.domain.model.Pagina;

// implementa los 4 casos de uso. SIN @Service: el núcleo no conoce Spring
public class EmpresaService implements CrearEmpresaUseCase, ConsultarEmpresasUseCase, ActualizarEmpresaUseCase,
        BorrarEmpresaUseCase, RepublicarEmpresasUseCase {

    private final EmpresaRepositoryPort empresaRepository;
    private final DatosRelacionadosPort datosRelacionados;
    private final EventosEmpresaPort eventos;

    public EmpresaService(EmpresaRepositoryPort empresaRepository, DatosRelacionadosPort datosRelacionados,
            EventosEmpresaPort eventos) {
        this.empresaRepository = empresaRepository;
        this.datosRelacionados = datosRelacionados;
        this.eventos = eventos;
    }

    @Override
    public Empresa crear(DatosEmpresa datos) {
        Empresa creada = empresaRepository.guardar(aNueva(datos)); // aNueva valida (400 si falta algo)
        eventos.empresaCreada(creada); // después de guardar: ya tiene id
        return creada;
    }

    @Override
    public List<Empresa> crearLote(List<DatosEmpresa> lote) {
        if (lote == null || lote.isEmpty()) {
            throw new IllegalArgumentException("La lista de empresas no puede estar vacía");
        }
        // primero se crean (y validan) TODAS; si una falla, salta la excepción y no se
        // guarda ninguna
        List<Empresa> empresas = lote.stream().map(this::aNueva).toList();
        List<Empresa> creadas = empresaRepository.guardarTodas(empresas);
        creadas.forEach(eventos::empresaCreada); // un evento por cada empresa
        return creadas;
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
    public Empresa actualizar(Long id, DatosEmpresa datos) {
        Empresa empresa = obtener(id); // 404 si no existe
        empresa.actualizar(datos.nombre(), datos.sector(), datos.provincia(), datos.estado()); // valida
        Empresa actualizada = empresaRepository.guardar(empresa);
        eventos.empresaActualizada(actualizada);
        return actualizada;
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
        eventos.empresaBorrada(id); // después de borrar: avisa a los demás servicios
    }

    @Override
    public int republicar() {
        // se recorren TODAS las empresas página a página (de 100 en 100, ordenadas por
        // id),
        // reutilizando la paginación: así nunca se cargan miles de empresas en memoria
        // de golpe
        int total = 0;
        int pagina = 0;
        Pagina<Empresa> actual;
        do {
            actual = empresaRepository.buscarTodas(pagina, TAMANO_MAXIMO, "id");
            // "Actualizada" y no "Creada": para los consumidores significa "guarda esto tal
            // cual"
            actual.contenido().forEach(eventos::empresaActualizada);
            total += actual.contenido().size();
            pagina++;
        } while (pagina < actual.totalPaginas());
        return total;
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
