package com.gestioncomercial.gestion_comercial.proyecto.application.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.gestioncomercial.gestion_comercial.compartido.Pagina;
import com.gestioncomercial.gestion_comercial.contacto.domain.exception.ContactoNoEncontradoException;
import com.gestioncomercial.gestion_comercial.exception.EmpresaNoEncontradaException;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.in.ActualizarProyectoUseCase;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.in.BorrarProyectoUseCase;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.in.CambiarFaseUseCase;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.in.ConsultarProyectosUseCase;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.in.CrearProyectoUseCase;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.in.DatosProyecto;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.in.ProyectoDetalle;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.out.ContactoDeProyectoPort;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.out.ContactoResumen;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.out.EmpresaDeProyectoPort;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.out.ProyectoRepositoryPort;
import com.gestioncomercial.gestion_comercial.proyecto.domain.exception.ProyectoNoEncontradoException;
import com.gestioncomercial.gestion_comercial.proyecto.domain.model.Fase;
import com.gestioncomercial.gestion_comercial.proyecto.domain.model.Proyecto;

// implementa los 5 casos de uso. SIN @Service: el núcleo no conoce Spring
public class ProyectoService implements CrearProyectoUseCase, ConsultarProyectosUseCase,
        ActualizarProyectoUseCase, CambiarFaseUseCase, BorrarProyectoUseCase {

    private final ProyectoRepositoryPort proyectoRepository;
    private final EmpresaDeProyectoPort empresas;
    private final ContactoDeProyectoPort contactos;

    public ProyectoService(ProyectoRepositoryPort proyectoRepository, EmpresaDeProyectoPort empresas,
            ContactoDeProyectoPort contactos) {
        this.proyectoRepository = proyectoRepository;
        this.empresas = empresas;
        this.contactos = contactos;
    }

    @Override
    public ProyectoDetalle crear(DatosProyecto datos) {
        Proyecto proyecto = Proyecto.nuevo(datos.titulo(), datos.presupuesto(), datos.fase(),
                datos.fechaEntrega(), datos.empresaId(), datos.contactoId()); // valida → 400
        String empresaNombre = nombreEmpresa(datos.empresaId()); // 404
        String contactoNombre = nombreContactoDeEmpresa(datos.contactoId(), datos.empresaId()); // 404 / 400
        return new ProyectoDetalle(proyectoRepository.guardar(proyecto), empresaNombre, contactoNombre);
    }

    // campos por los que se puede ordenar (si no, la BD daría error 500 con un campo inventado)
    private static final Set<String> CAMPOS_ORDENABLES = Set.of("id", "titulo", "presupuesto", "fase",
            "fechaEntrega", "empresaId");

    @Override
    public Pagina<ProyectoDetalle> listar(Fase fase, int pagina, int tamano, String ordenarPor) {
        Pagina.validar(pagina, tamano, ordenarPor, CAMPOS_ORDENABLES); // 400 si algo no cuadra
        Pagina<Proyecto> proyectos = fase == null
                ? proyectoRepository.buscarTodos(pagina, tamano, ordenarPor)
                : proyectoRepository.buscarPorFase(fase, pagina, tamano, ordenarPor);
        // solo se piden los nombres (empresa y contacto) de ESTA página, no de todas
        return proyectos.conContenido(conNombres(proyectos.contenido()));
    }

    @Override
    public ProyectoDetalle buscarPorId(Long id) {
        return conNombres(List.of(obtener(id))).get(0);
    }

    @Override
    public List<ProyectoDetalle> listarPorEmpresa(Long empresaId) {
        nombreEmpresa(empresaId); // 404 si la empresa no existe
        return conNombres(proyectoRepository.buscarPorEmpresa(empresaId));
    }

    @Override
    public ProyectoDetalle actualizar(Long id, DatosProyecto datos) {
        Proyecto proyecto = obtener(id); // 404
        proyecto.actualizar(datos.titulo(), datos.presupuesto(), datos.fase(), datos.fechaEntrega(),
                datos.empresaId(), datos.contactoId()); // valida → 400
        String empresaNombre = nombreEmpresa(datos.empresaId());
        String contactoNombre = nombreContactoDeEmpresa(datos.contactoId(), datos.empresaId());
        return new ProyectoDetalle(proyectoRepository.guardar(proyecto), empresaNombre, contactoNombre);
    }

    @Override
    public ProyectoDetalle cambiarFase(Long id, Fase fase) {
        Proyecto proyecto = obtener(id); // 404
        proyecto.cambiarFase(fase); // la regla (fase obligatoria) está en el dominio
        return conNombres(List.of(proyectoRepository.guardar(proyecto))).get(0);
    }

    @Override
    public void borrar(Long id) {
        obtener(id); // 404
        proyectoRepository.borrar(id);
    }

    private Proyecto obtener(Long id) {
        return proyectoRepository.buscarPorId(id)
                .orElseThrow(() -> new ProyectoNoEncontradoException(id));
    }

    private String nombreEmpresa(Long empresaId) {
        return empresas.buscarNombre(empresaId)
                .orElseThrow(() -> new EmpresaNoEncontradaException(empresaId));
    }

    // el contacto es opcional; si viene, tiene que existir y ser de la misma empresa
    private String nombreContactoDeEmpresa(Long contactoId, Long empresaId) {
        if (contactoId == null) {
            return null;
        }
        ContactoResumen contacto = contactos.buscar(contactoId)
                .orElseThrow(() -> new ContactoNoEncontradoException(contactoId));
        if (!contacto.perteneceA(empresaId)) {
            throw new IllegalArgumentException("El contacto " + contactoId + " no pertenece a la empresa "
                    + empresaId);
        }
        return contacto.nombre();
    }

    // añade los nombres de empresa y contacto, preguntando UNA vez por cada id
    private List<ProyectoDetalle> conNombres(List<Proyecto> proyectos) {
        Map<Long, String> nombresEmpresa = new HashMap<>();
        Map<Long, String> nombresContacto = new HashMap<>();
        return proyectos.stream()
                .map(o -> new ProyectoDetalle(o,
                        nombresEmpresa.computeIfAbsent(o.getEmpresaId(), this::nombreEmpresa),
                        o.getContactoId() == null ? null
                                : nombresContacto.computeIfAbsent(o.getContactoId(),
                                        id -> contactos.buscar(id).map(ContactoResumen::nombre).orElse(null))))
                .toList();
    }
}
