package com.gestioncomercial.gestion_comercial.contacto.infrastructure.web;

import java.util.List;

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

import com.gestioncomercial.gestion_comercial.compartido.Pagina;
import com.gestioncomercial.gestion_comercial.contacto.application.port.in.ActualizarContactoUseCase;
import com.gestioncomercial.gestion_comercial.contacto.application.port.in.BorrarContactoUseCase;
import com.gestioncomercial.gestion_comercial.contacto.application.port.in.ConsultarContactosUseCase;
import com.gestioncomercial.gestion_comercial.contacto.application.port.in.ContactoDetalle;
import com.gestioncomercial.gestion_comercial.contacto.application.port.in.CrearContactoUseCase;
import com.gestioncomercial.gestion_comercial.contacto.infrastructure.web.dto.ContactoRequest;
import com.gestioncomercial.gestion_comercial.contacto.infrastructure.web.dto.ContactoResponse;

// adaptador de ENTRADA: traduce HTTP ⇄ casos de uso. Las URLs son las mismas de siempre
@Tag(name = "Contactos", description = "Personas de contacto de cada empresa")
@RestController
@RequestMapping("/api")
public class ContactoController {

    private final CrearContactoUseCase crearUseCase;
    private final ConsultarContactosUseCase consultarUseCase;
    private final ActualizarContactoUseCase actualizarUseCase;
    private final BorrarContactoUseCase borrarUseCase;

    public ContactoController(CrearContactoUseCase crearUseCase, ConsultarContactosUseCase consultarUseCase,
            ActualizarContactoUseCase actualizarUseCase, BorrarContactoUseCase borrarUseCase) {
        this.crearUseCase = crearUseCase;
        this.consultarUseCase = consultarUseCase;
        this.actualizarUseCase = actualizarUseCase;
        this.borrarUseCase = borrarUseCase;
    }

    // GET /api/contactos?page=0&size=20&sort=nombre (los tres son opcionales)
    @Operation(summary = "Listar contactos (paginado)",
            description = "Parámetros opcionales: page (0), size (20, máximo 100) y sort (nombre)")
    @ApiResponse(responseCode = "200", description = "Página de contactos")
    @ApiResponse(responseCode = "400", description = "page, size o sort no válidos")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @GetMapping("/contactos")
    public Pagina<ContactoResponse> listar(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "nombre") String sort) {
        return consultarUseCase.listar(page, size, sort).map(ContactoResponse::desde);
    }

    @Operation(summary = "Obtener un contacto")
    @ApiResponse(responseCode = "200", description = "El contacto, con el nombre de su empresa")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "404", description = "No existe el contacto")
    @GetMapping("/contactos/{id}")
    public ContactoResponse buscarPorId(@PathVariable Long id) {
        return ContactoResponse.desde(consultarUseCase.buscarPorId(id));
    }

    // contactos de una empresa: /api/empresas/1/contactos
    @Operation(summary = "Contactos de una empresa",
            description = "Lista completa, sin paginar (una empresa tiene pocos contactos)")
    @ApiResponse(responseCode = "200", description = "Contactos de la empresa")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "404", description = "No existe la empresa")
    @GetMapping("/empresas/{empresaId}/contactos")
    public List<ContactoResponse> listarPorEmpresa(@PathVariable Long empresaId) {
        return aResponse(consultarUseCase.listarPorEmpresa(empresaId));
    }

    @Operation(summary = "Registrar un contacto",
            description = "La empresa tiene que existir en empresa-service")
    @ApiResponse(responseCode = "201", description = "Contacto creado")
    @ApiResponse(responseCode = "400", description = "Faltan datos obligatorios")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "404", description = "No existe la empresa")
    @ApiResponse(responseCode = "503", description = "empresa-service no responde")
    @PostMapping("/contactos")
    @ResponseStatus(HttpStatus.CREATED)
    public ContactoResponse crear(@RequestBody ContactoRequest contacto) {
        return ContactoResponse.desde(crearUseCase.crear(contacto.aDatos()));
    }

    @Operation(summary = "Actualizar un contacto", description = "Puede cambiar de empresa")
    @ApiResponse(responseCode = "200", description = "Contacto actualizado")
    @ApiResponse(responseCode = "400", description = "Faltan datos obligatorios")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "404", description = "No existe el contacto o la empresa")
    @ApiResponse(responseCode = "503", description = "empresa-service no responde")
    @PutMapping("/contactos/{id}")
    public ContactoResponse actualizar(@PathVariable Long id, @RequestBody ContactoRequest contacto) {
        return ContactoResponse.desde(actualizarUseCase.actualizar(id, contacto.aDatos()));
    }

    @Operation(summary = "Eliminar un contacto",
            description = "Solo ADMIN. No se puede si aparece en alguna oportunidad")
    @ApiResponse(responseCode = "204", description = "Contacto eliminado")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "403", description = "El usuario no es ADMIN")
    @ApiResponse(responseCode = "404", description = "No existe el contacto")
    @ApiResponse(responseCode = "409", description = "El contacto tiene oportunidades")
    @DeleteMapping("/contactos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void borrar(@PathVariable Long id) {
        borrarUseCase.borrar(id);
    }

    private List<ContactoResponse> aResponse(List<ContactoDetalle> detalles) {
        return detalles.stream().map(ContactoResponse::desde).toList();
    }
}
