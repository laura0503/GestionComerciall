package com.gestioncomercial.gestion_comercial.proyecto.infrastructure.web;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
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

import com.gestioncomercial.gestion_comercial.compartido.Pagina;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.in.ActualizarProyectoUseCase;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.in.BorrarProyectoUseCase;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.in.CambiarFaseUseCase;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.in.ConsultarProyectosUseCase;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.in.CrearProyectoUseCase;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.in.ProyectoDetalle;
import com.gestioncomercial.gestion_comercial.proyecto.domain.model.Fase;
import com.gestioncomercial.gestion_comercial.proyecto.infrastructure.web.dto.CambioFaseRequest;
import com.gestioncomercial.gestion_comercial.proyecto.infrastructure.web.dto.ProyectoRequest;
import com.gestioncomercial.gestion_comercial.proyecto.infrastructure.web.dto.ProyectoResponse;

// adaptador de ENTRADA: traduce HTTP ⇄ casos de uso. Las URLs son las mismas de siempre
@Tag(name = "Proyectos", description = "Proyectos de decoración: fases, presupuesto y fecha de entrega")
@RestController
@RequestMapping("/api")
public class ProyectoController {

    private final CrearProyectoUseCase crearUseCase;
    private final ConsultarProyectosUseCase consultarUseCase;
    private final ActualizarProyectoUseCase actualizarUseCase;
    private final CambiarFaseUseCase cambiarFaseUseCase;
    private final BorrarProyectoUseCase borrarUseCase;

    public ProyectoController(CrearProyectoUseCase crearUseCase,
            ConsultarProyectosUseCase consultarUseCase, ActualizarProyectoUseCase actualizarUseCase,
            CambiarFaseUseCase cambiarFaseUseCase, BorrarProyectoUseCase borrarUseCase) {
        this.crearUseCase = crearUseCase;
        this.consultarUseCase = consultarUseCase;
        this.actualizarUseCase = actualizarUseCase;
        this.cambiarFaseUseCase = cambiarFaseUseCase;
        this.borrarUseCase = borrarUseCase;
    }

    // /api/proyectos → de todas las fases; ?fase=DISENO → filtrados.
    // Paginado: ?page=0&size=20&sort=id (los tres son opcionales)
    @Operation(summary = "Listar proyectos (paginado)",
            description = "Filtro opcional ?fase=DISENO. Paginación opcional: page (0), size (20, "
                    + "máximo 100) y sort (id)")
    @ApiResponse(responseCode = "200", description = "Página de proyectos")
    @ApiResponse(responseCode = "400", description = "Fase, page, size o sort no válidos")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @GetMapping("/proyectos")
    public Pagina<ProyectoResponse> listar(
            @RequestParam(required = false) Fase fase,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id") String sort) {
        return consultarUseCase.listar(fase, page, size, sort).map(ProyectoResponse::desde);
    }

    @Operation(summary = "Obtener un proyecto")
    @ApiResponse(responseCode = "200", description = "El proyecto, con los nombres de su cliente y su "
            + "contacto")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "404", description = "No existe el proyecto")
    @GetMapping("/proyectos/{id}")
    public ProyectoResponse buscarPorId(@PathVariable Long id) {
        return ProyectoResponse.desde(consultarUseCase.buscarPorId(id));
    }

    // proyectos de un cliente: /api/clientes/1/proyectos
    @Operation(summary = "Proyectos de un cliente", description = "Lista completa, sin paginar")
    @ApiResponse(responseCode = "200", description = "Proyectos del cliente")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "404", description = "No existe el cliente")
    @GetMapping("/clientes/{clienteId}/proyectos")
    public List<ProyectoResponse> listarPorCliente(@PathVariable Long clienteId) {
        return aResponse(consultarUseCase.listarPorCliente(clienteId));
    }

    @Operation(summary = "Registrar un proyecto",
            description = "El contacto, si se indica, tiene que ser del mismo cliente")
    @ApiResponse(responseCode = "201", description = "Proyecto creado")
    @ApiResponse(responseCode = "400", description = "Datos no válidos o el contacto es de otro cliente")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "404", description = "No existe el cliente o el contacto")
    @PostMapping("/proyectos")
    @ResponseStatus(HttpStatus.CREATED)
    public ProyectoResponse crear(@Valid @RequestBody ProyectoRequest proyecto) {
        return ProyectoResponse.desde(crearUseCase.crear(proyecto.aDatos()));
    }

    @Operation(summary = "Actualizar un proyecto")
    @ApiResponse(responseCode = "200", description = "Proyecto actualizado")
    @ApiResponse(responseCode = "400", description = "Datos no válidos o el contacto es de otro cliente")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "404", description = "No existe el proyecto, el cliente o el contacto")
    @PutMapping("/proyectos/{id}")
    public ProyectoResponse actualizar(@PathVariable Long id, @Valid @RequestBody ProyectoRequest proyecto) {
        return ProyectoResponse.desde(actualizarUseCase.actualizar(id, proyecto.aDatos()));
    }

    // cambia solo la fase: PATCH /api/proyectos/1/fase con { "fase": "OBRA" }
    @Operation(summary = "Mover el proyecto a otra fase",
            description = "Cuerpo: { \"fase\": \"OBRA\" }")
    @ApiResponse(responseCode = "200", description = "Fase cambiada")
    @ApiResponse(responseCode = "400", description = "Fase vacía o que no existe")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "404", description = "No existe el proyecto")
    @PatchMapping("/proyectos/{id}/fase")
    public ProyectoResponse cambiarFase(@PathVariable Long id, @Valid @RequestBody CambioFaseRequest cambio) {
        return ProyectoResponse.desde(cambiarFaseUseCase.cambiarFase(id, cambio.fase()));
    }

    @Operation(summary = "Eliminar un proyecto", description = "Solo ADMIN")
    @ApiResponse(responseCode = "204", description = "Proyecto eliminado")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "403", description = "El usuario no es ADMIN")
    @ApiResponse(responseCode = "404", description = "No existe el proyecto")
    @DeleteMapping("/proyectos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void borrar(@PathVariable Long id) {
        borrarUseCase.borrar(id);
    }

    private List<ProyectoResponse> aResponse(List<ProyectoDetalle> detalles) {
        return detalles.stream().map(ProyectoResponse::desde).toList();
    }
}
