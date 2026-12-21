package com.gestioncomercial.gestion_comercial.proyecto.application.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.gestioncomercial.gestion_comercial.compartido.Pagina;
import com.gestioncomercial.gestion_comercial.contacto.domain.exception.ContactoNoEncontradoException;
import com.gestioncomercial.gestion_comercial.exception.ClienteNoEncontradoException;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.in.ActualizarProyectoUseCase;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.in.BorrarProyectoUseCase;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.in.CambiarFaseUseCase;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.in.ConsultarProyectosUseCase;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.in.CrearProyectoUseCase;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.in.DatosProyecto;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.in.ProyectoDetalle;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.out.ContactoDeProyectoPort;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.out.ContactoResumen;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.out.ClienteDeProyectoPort;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.out.ProyectoRepositoryPort;
import com.gestioncomercial.gestion_comercial.proyecto.domain.exception.ProyectoNoEncontradoException;
import com.gestioncomercial.gestion_comercial.proyecto.domain.model.Fase;
import com.gestioncomercial.gestion_comercial.proyecto.domain.model.Proyecto;

// implementa los 5 casos de uso. SIN @Service: el núcleo no conoce Spring
public class ProyectoService implements CrearProyectoUseCase, ConsultarProyectosUseCase,
        ActualizarProyectoUseCase, CambiarFaseUseCase, BorrarProyectoUseCase {

    private final ProyectoRepositoryPort proyectoRepository;
    private final ClienteDeProyectoPort clientes;
    private final ContactoDeProyectoPort contactos;

    public ProyectoService(ProyectoRepositoryPort proyectoRepository, ClienteDeProyectoPort clientes,
            ContactoDeProyectoPort contactos) {
        this.proyectoRepository = proyectoRepository;
        this.clientes = clientes;
        this.contactos = contactos;
    }

    @Override
    public ProyectoDetalle crear(DatosProyecto datos) {
        Proyecto proyecto = Proyecto.nuevo(datos.titulo(), datos.presupuesto(), datos.fase(),
                datos.fechaEntrega(), datos.clienteId(), datos.contactoId()); // valida → 400
        String clienteNombre = nombreCliente(datos.clienteId()); // 404
        String contactoNombre = nombreContactoDeCliente(datos.contactoId(), datos.clienteId()); // 404 / 400
        return new ProyectoDetalle(proyectoRepository.guardar(proyecto), clienteNombre, contactoNombre);
    }

    // campos por los que se puede ordenar (si no, la BD daría error 500 con un campo inventado)
    private static final Set<String> CAMPOS_ORDENABLES = Set.of("id", "titulo", "presupuesto", "fase",
            "fechaEntrega", "clienteId");

    @Override
    public Pagina<ProyectoDetalle> listar(Fase fase, int pagina, int tamano, String ordenarPor) {
        Pagina.validar(pagina, tamano, ordenarPor, CAMPOS_ORDENABLES); // 400 si algo no cuadra
        Pagina<Proyecto> proyectos = fase == null
                ? proyectoRepository.buscarTodos(pagina, tamano, ordenarPor)
                : proyectoRepository.buscarPorFase(fase, pagina, tamano, ordenarPor);
        // solo se piden los nombres (cliente y contacto) de ESTA página, no de todas
        return proyectos.conContenido(conNombres(proyectos.contenido()));
    }

    @Override
    public ProyectoDetalle buscarPorId(Long id) {
        return conNombres(List.of(obtener(id))).get(0);
    }

    @Override
    public List<ProyectoDetalle> listarPorCliente(Long clienteId) {
        nombreCliente(clienteId); // 404 si el cliente no existe
        return conNombres(proyectoRepository.buscarPorCliente(clienteId));
    }

    @Override
    public ProyectoDetalle actualizar(Long id, DatosProyecto datos) {
        Proyecto proyecto = obtener(id); // 404
        proyecto.actualizar(datos.titulo(), datos.presupuesto(), datos.fase(), datos.fechaEntrega(),
                datos.clienteId(), datos.contactoId()); // valida → 400
        String clienteNombre = nombreCliente(datos.clienteId());
        String contactoNombre = nombreContactoDeCliente(datos.contactoId(), datos.clienteId());
        return new ProyectoDetalle(proyectoRepository.guardar(proyecto), clienteNombre, contactoNombre);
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

    private String nombreCliente(Long clienteId) {
        return clientes.buscarNombre(clienteId)
                .orElseThrow(() -> new ClienteNoEncontradoException(clienteId));
    }

    // el contacto es opcional; si viene, tiene que existir y ser de el mismo cliente
    private String nombreContactoDeCliente(Long contactoId, Long clienteId) {
        if (contactoId == null) {
            return null;
        }
        ContactoResumen contacto = contactos.buscar(contactoId)
                .orElseThrow(() -> new ContactoNoEncontradoException(contactoId));
        if (!contacto.perteneceA(clienteId)) {
            throw new IllegalArgumentException("El contacto " + contactoId + " no pertenece al cliente "
                    + clienteId);
        }
        return contacto.nombre();
    }

    // añade los nombres de cliente y contacto, preguntando UNA vez por cada id
    private List<ProyectoDetalle> conNombres(List<Proyecto> proyectos) {
        Map<Long, String> nombresCliente = new HashMap<>();
        Map<Long, String> nombresContacto = new HashMap<>();
        return proyectos.stream()
                .map(o -> new ProyectoDetalle(o,
                        nombresCliente.computeIfAbsent(o.getClienteId(), this::nombreCliente),
                        o.getContactoId() == null ? null
                                : nombresContacto.computeIfAbsent(o.getContactoId(),
                                        id -> contactos.buscar(id).map(ContactoResumen::nombre).orElse(null))))
                .toList();
    }
}
