package com.gestioncomercial.gestion_comercial.contacto.application.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.gestioncomercial.gestion_comercial.compartido.Pagina;
import com.gestioncomercial.gestion_comercial.contacto.application.port.in.ActualizarContactoUseCase;
import com.gestioncomercial.gestion_comercial.contacto.application.port.in.BorrarContactoUseCase;
import com.gestioncomercial.gestion_comercial.contacto.application.port.in.ConsultarContactosUseCase;
import com.gestioncomercial.gestion_comercial.contacto.application.port.in.ContactoDetalle;
import com.gestioncomercial.gestion_comercial.contacto.application.port.in.CrearContactoUseCase;
import com.gestioncomercial.gestion_comercial.contacto.application.port.in.DatosContacto;
import com.gestioncomercial.gestion_comercial.contacto.application.port.out.ContactoRepositoryPort;
import com.gestioncomercial.gestion_comercial.contacto.application.port.out.ClienteDeContactoPort;
import com.gestioncomercial.gestion_comercial.contacto.application.port.out.ProyectosDeContactoPort;
import com.gestioncomercial.gestion_comercial.contacto.domain.exception.ContactoNoEncontradoException;
import com.gestioncomercial.gestion_comercial.contacto.domain.model.Contacto;
import com.gestioncomercial.gestion_comercial.compartido.ClienteNoEncontradoException;
import com.gestioncomercial.gestion_comercial.compartido.ConflictoException;

// implementa los 4 casos de uso. SIN @Service: el núcleo no conoce Spring
public class ContactoService implements CrearContactoUseCase, ConsultarContactosUseCase, ActualizarContactoUseCase,
        BorrarContactoUseCase {

    private final ContactoRepositoryPort contactoRepository;
    private final ClienteDeContactoPort clientes;
    private final ProyectosDeContactoPort proyectos;

    public ContactoService(ContactoRepositoryPort contactoRepository, ClienteDeContactoPort clientes,
            ProyectosDeContactoPort proyectos) {
        this.contactoRepository = contactoRepository;
        this.clientes = clientes;
        this.proyectos = proyectos;
    }

    @Override
    public ContactoDetalle crear(DatosContacto datos) {
        Contacto contacto = Contacto.nuevo(datos.nombre(), datos.apellidos(), datos.cargo(), datos.email(),
                datos.telefono(), datos.clienteId()); // valida → 400
        String clienteNombre = nombreCliente(datos.clienteId()); // 404 si el cliente no existe
        return new ContactoDetalle(contactoRepository.guardar(contacto), clienteNombre);
    }

    // campos por los que se puede ordenar (si no, la BD daría error 500 con un campo inventado)
    private static final Set<String> CAMPOS_ORDENABLES = Set.of("id", "nombre", "apellidos", "cargo", "email",
            "clienteId");

    @Override
    public Pagina<ContactoDetalle> listar(int pagina, int tamano, String ordenarPor) {
        Pagina.validar(pagina, tamano, ordenarPor, CAMPOS_ORDENABLES); // 400 si algo no cuadra
        Pagina<Contacto> contactos = contactoRepository.buscarTodos(pagina, tamano, ordenarPor);
        // solo se piden a cliente-service los nombres de ESTA página, no de todos
        return contactos.conContenido(conNombres(contactos.contenido()));
    }

    @Override
    public ContactoDetalle buscarPorId(Long id) {
        Contacto contacto = obtener(id);
        return new ContactoDetalle(contacto, nombreCliente(contacto.getClienteId()));
    }

    @Override
    public List<ContactoDetalle> listarPorCliente(Long clienteId) {
        String clienteNombre = nombreCliente(clienteId); // 404 si el cliente no existe
        return contactoRepository.buscarPorCliente(clienteId).stream()
                .map(contacto -> new ContactoDetalle(contacto, clienteNombre))
                .toList();
    }

    @Override
    public ContactoDetalle actualizar(Long id, DatosContacto datos) {
        Contacto contacto = obtener(id); // 404 si no existe
        contacto.actualizar(datos.nombre(), datos.apellidos(), datos.cargo(), datos.email(), datos.telefono(),
                datos.clienteId()); // valida → 400
        String clienteNombre = nombreCliente(datos.clienteId()); // 404 si el nuevo cliente no existe
        return new ContactoDetalle(contactoRepository.guardar(contacto), clienteNombre);
    }

    @Override
    public void borrar(Long id) {
        obtener(id); // 404 si no existe
        if (proyectos.tieneProyectos(id)) {
            throw new ConflictoException("No se puede borrar el contacto " + id + " porque tiene proyectos");
        }
        contactoRepository.borrar(id);
    }

    private Contacto obtener(Long id) {
        return contactoRepository.buscarPorId(id)
                .orElseThrow(() -> new ContactoNoEncontradoException(id));
    }

    // nombre del cliente o 404 si no existe
    private String nombreCliente(Long clienteId) {
        return clientes.buscarNombre(clienteId)
                .orElseThrow(() -> new ClienteNoEncontradoException(clienteId));
    }

    // añade el nombre del cliente a cada contacto, preguntando UNA vez por cliente
    private List<ContactoDetalle> conNombres(List<Contacto> contactos) {
        Map<Long, String> nombres = new HashMap<>();
        return contactos.stream()
                .map(c -> new ContactoDetalle(c, nombres.computeIfAbsent(c.getClienteId(), this::nombreCliente)))
                .toList();
    }

    // solo mira nuestra BD: no llama a cliente-service (sería un círculo, es él quien pregunta)
    @Override
    public boolean tieneContactos(Long clienteId) {
        return contactoRepository.existeDeCliente(clienteId);
    }
}
