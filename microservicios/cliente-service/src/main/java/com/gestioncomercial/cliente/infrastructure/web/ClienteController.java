package com.gestioncomercial.cliente.infrastructure.web;

import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.gestioncomercial.cliente.application.port.in.ActualizarClienteUseCase;
import com.gestioncomercial.cliente.application.port.in.BorrarClienteUseCase;
import com.gestioncomercial.cliente.application.port.in.ConsultarClientesUseCase;
import com.gestioncomercial.cliente.application.port.in.CrearClienteUseCase;
import com.gestioncomercial.cliente.application.port.in.RepublicarClientesUseCase;
import com.gestioncomercial.cliente.domain.model.Cliente;
import com.gestioncomercial.cliente.domain.model.Pagina;
import com.gestioncomercial.cliente.infrastructure.web.dto.ClienteRequest;
import com.gestioncomercial.cliente.infrastructure.web.dto.ClienteResponse;

// adaptador de ENTRADA: traduce HTTP ⇄ casos de uso. Las URLs son las mismas de siempre
@Tag(name = "Clientes", description = "Alta, consulta, búsqueda y borrado de clientes")
@RestController
@RequestMapping("/api/clientes")
public class ClienteController {

    private final CrearClienteUseCase crearUseCase;
    private final ConsultarClientesUseCase consultarUseCase;
    private final ActualizarClienteUseCase actualizarUseCase;
    private final BorrarClienteUseCase borrarUseCase;
    private final RepublicarClientesUseCase republicarUseCase;

    public ClienteController(CrearClienteUseCase crearUseCase, ConsultarClientesUseCase consultarUseCase,
            ActualizarClienteUseCase actualizarUseCase, BorrarClienteUseCase borrarUseCase,
            RepublicarClientesUseCase republicarUseCase) {
        this.crearUseCase = crearUseCase;
        this.consultarUseCase = consultarUseCase;
        this.actualizarUseCase = actualizarUseCase;
        this.borrarUseCase = borrarUseCase;
        this.republicarUseCase = republicarUseCase;
    }

    @Operation(summary = "Obtener un cliente")
    @ApiResponse(responseCode = "200", description = "El cliente")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "404", description = "No existe el cliente")
    @GetMapping("/{id}")
    public ClienteResponse buscarPorId(@PathVariable Long id) {
        return ClienteResponse.desde(consultarUseCase.buscarPorId(id));
    }

    // GET /api/clientes?page=0&size=20&sort=nombre (los tres son opcionales)
    @Operation(summary = "Listar clientes (paginado)", description = "Parámetros opcionales: page (0), size (20, máximo 100) y sort (nombre)")
    @ApiResponse(responseCode = "200", description = "Página de clientes")
    @ApiResponse(responseCode = "400", description = "page, size o sort no válidos")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @GetMapping
    public Pagina<ClienteResponse> listar(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "nombre") String sort) {
        // map: Cliente → ClienteResponse, sin perder los datos de la paginación
        return consultarUseCase.listar(page, size, sort).map(ClienteResponse::desde);
    }

    @Operation(summary = "Registrar un cliente")
    @ApiResponse(responseCode = "201", description = "Cliente creado")
    @ApiResponse(responseCode = "400", description = "Faltan datos obligatorios")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClienteResponse crearClientes(@Valid @RequestBody ClienteRequest cliente) {
        return ClienteResponse.desde(crearUseCase.crear(cliente.aDatos()));
    }

    @Operation(summary = "Registrar varios clientes", description = "Todos o ninguno: si uno no es válido, no se guarda ninguno")
    @ApiResponse(responseCode = "201", description = "Clientes creados")
    @ApiResponse(responseCode = "400", description = "Lista vacía o algun cliente no válida")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @PostMapping("/lote")
    @ResponseStatus(HttpStatus.CREATED)
    public List<ClienteResponse> crearLote(@RequestBody List<ClienteRequest> clientes) {
        return aResponse(crearUseCase.crearLote(clientes.stream().map(ClienteRequest::aDatos).toList()));
    }

    @Operation(summary = "Actualizar un cliente")
    @ApiResponse(responseCode = "200", description = "Cliente actualizado")
    @ApiResponse(responseCode = "400", description = "Faltan datos obligatorios")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "404", description = "No existe el cliente")
    @PutMapping("/{id}")
    public ClienteResponse actualizarClientes(@PathVariable Long id, @Valid @RequestBody ClienteRequest cliente) {
        return ClienteResponse.desde(actualizarUseCase.actualizar(id, cliente.aDatos()));
    }

    @Operation(summary = "Eliminar un cliente", description = "Solo ADMIN. Antes pregunta al monolito y a cita-service si tiene datos "
            + "relacionados")
    @ApiResponse(responseCode = "204", description = "Cliente eliminado")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "403", description = "El usuario no es ADMIN")
    @ApiResponse(responseCode = "404", description = "No existe el cliente")
    @ApiResponse(responseCode = "409", description = "Tiene contactos, proyectos o citas")
    @ApiResponse(responseCode = "503", description = "Otro servicio no responde")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarCliente(@PathVariable Long id) {
        borrarUseCase.borrar(id);
    }

    // lista de dominio → lista de DTOs
    private List<ClienteResponse> aResponse(List<Cliente> clientes) {
        return clientes.stream().map(ClienteResponse::desde).toList();
    }

    // GET /api/clientes/buscar?provincia=Madrid&page=0&size=20&sort=nombre
    @Operation(summary = "Buscar clientes (paginado)", description = "Filtros opcionales y combinables: nombre (contiene, sin distinguir mayúsculas), "
            + "sector, provincia y estado. Paginación: page, size y sort")
    @ApiResponse(responseCode = "200", description = "Página de clientes que cumplen los filtros")
    @ApiResponse(responseCode = "400", description = "page, size o sort no válidos")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @GetMapping("/buscar")
    public Pagina<ClienteResponse> buscar(
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String sector,
            @RequestParam(required = false) String provincia,
            @RequestParam(required = false) String estado,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "nombre") String sort) {
        return consultarUseCase.buscar(nombre, sector, provincia, estado, page, size, sort)
                .map(ClienteResponse::desde);
    }

    @Operation(summary = "Republicar todos los clientes en Kafka",
            description = "Solo ADMIN. Publica un evento ClienteActualizado por cada cliente, para que los "
                    + "demás servicios rellenen su copia local (carga inicial o servicio nuevo)")
    @ApiResponse(responseCode = "200", description = "Cuántas clientes se han publicado")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "403", description = "El usuario no es ADMIN")
    @PostMapping("/republicar")
    public Map<String, Integer> republicar() {
        return Map.of("clientesPublicadas", republicarUseCase.republicar());
    }
}
