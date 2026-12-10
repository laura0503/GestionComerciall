package com.gestioncomercial.empresa.infrastructure.web;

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

import com.gestioncomercial.empresa.application.port.in.ActualizarEmpresaUseCase;
import com.gestioncomercial.empresa.application.port.in.BorrarEmpresaUseCase;
import com.gestioncomercial.empresa.application.port.in.ConsultarEmpresasUseCase;
import com.gestioncomercial.empresa.application.port.in.CrearEmpresaUseCase;
import com.gestioncomercial.empresa.application.port.in.RepublicarEmpresasUseCase;
import com.gestioncomercial.empresa.domain.model.Empresa;
import com.gestioncomercial.empresa.domain.model.Pagina;
import com.gestioncomercial.empresa.infrastructure.web.dto.EmpresaRequest;
import com.gestioncomercial.empresa.infrastructure.web.dto.EmpresaResponse;

// adaptador de ENTRADA: traduce HTTP ⇄ casos de uso. Las URLs son las mismas de siempre
@Tag(name = "Empresas", description = "Alta, consulta, búsqueda y borrado de empresas")
@RestController
@RequestMapping("/api/empresas")
public class EmpresaController {

    private final CrearEmpresaUseCase crearUseCase;
    private final ConsultarEmpresasUseCase consultarUseCase;
    private final ActualizarEmpresaUseCase actualizarUseCase;
    private final BorrarEmpresaUseCase borrarUseCase;
    private final RepublicarEmpresasUseCase republicarUseCase;

    public EmpresaController(CrearEmpresaUseCase crearUseCase, ConsultarEmpresasUseCase consultarUseCase,
            ActualizarEmpresaUseCase actualizarUseCase, BorrarEmpresaUseCase borrarUseCase,
            RepublicarEmpresasUseCase republicarUseCase) {
        this.crearUseCase = crearUseCase;
        this.consultarUseCase = consultarUseCase;
        this.actualizarUseCase = actualizarUseCase;
        this.borrarUseCase = borrarUseCase;
        this.republicarUseCase = republicarUseCase;
    }

    @Operation(summary = "Obtener una empresa")
    @ApiResponse(responseCode = "200", description = "La empresa")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "404", description = "No existe la empresa")
    @GetMapping("/{id}")
    public EmpresaResponse buscarPorId(@PathVariable Long id) {
        return EmpresaResponse.desde(consultarUseCase.buscarPorId(id));
    }

    // GET /api/empresas?page=0&size=20&sort=nombre (los tres son opcionales)
    @Operation(summary = "Listar empresas (paginado)", description = "Parámetros opcionales: page (0), size (20, máximo 100) y sort (nombre)")
    @ApiResponse(responseCode = "200", description = "Página de empresas")
    @ApiResponse(responseCode = "400", description = "page, size o sort no válidos")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @GetMapping
    public Pagina<EmpresaResponse> listar(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "nombre") String sort) {
        // map: Empresa → EmpresaResponse, sin perder los datos de la paginación
        return consultarUseCase.listar(page, size, sort).map(EmpresaResponse::desde);
    }

    @Operation(summary = "Registrar una empresa")
    @ApiResponse(responseCode = "201", description = "Empresa creada")
    @ApiResponse(responseCode = "400", description = "Faltan datos obligatorios")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EmpresaResponse crearEmpresas(@Valid @RequestBody EmpresaRequest empresa) {
        return EmpresaResponse.desde(crearUseCase.crear(empresa.aDatos()));
    }

    @Operation(summary = "Registrar varias empresas", description = "Todas o ninguna: si una no es válida, no se guarda ninguna")
    @ApiResponse(responseCode = "201", description = "Empresas creadas")
    @ApiResponse(responseCode = "400", description = "Lista vacía o alguna empresa no válida")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @PostMapping("/lote")
    @ResponseStatus(HttpStatus.CREATED)
    public List<EmpresaResponse> crearLote(@RequestBody List<EmpresaRequest> empresas) {
        return aResponse(crearUseCase.crearLote(empresas.stream().map(EmpresaRequest::aDatos).toList()));
    }

    @Operation(summary = "Actualizar una empresa")
    @ApiResponse(responseCode = "200", description = "Empresa actualizada")
    @ApiResponse(responseCode = "400", description = "Faltan datos obligatorios")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "404", description = "No existe la empresa")
    @PutMapping("/{id}")
    public EmpresaResponse actualizarEmpresas(@PathVariable Long id, @Valid @RequestBody EmpresaRequest empresa) {
        return EmpresaResponse.desde(actualizarUseCase.actualizar(id, empresa.aDatos()));
    }

    @Operation(summary = "Eliminar una empresa", description = "Solo ADMIN. Antes pregunta al monolito y a actividad-service si tiene datos "
            + "relacionados")
    @ApiResponse(responseCode = "204", description = "Empresa eliminada")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "403", description = "El usuario no es ADMIN")
    @ApiResponse(responseCode = "404", description = "No existe la empresa")
    @ApiResponse(responseCode = "409", description = "Tiene contactos, oportunidades o actividades")
    @ApiResponse(responseCode = "503", description = "Otro servicio no responde")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarEmpresa(@PathVariable Long id) {
        borrarUseCase.borrar(id);
    }

    // lista de dominio → lista de DTOs
    private List<EmpresaResponse> aResponse(List<Empresa> empresas) {
        return empresas.stream().map(EmpresaResponse::desde).toList();
    }

    // GET /api/empresas/buscar?provincia=Madrid&page=0&size=20&sort=nombre
    @Operation(summary = "Buscar empresas (paginado)", description = "Filtros opcionales y combinables: nombre (contiene, sin distinguir mayúsculas), "
            + "sector, provincia y estado. Paginación: page, size y sort")
    @ApiResponse(responseCode = "200", description = "Página de empresas que cumplen los filtros")
    @ApiResponse(responseCode = "400", description = "page, size o sort no válidos")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @GetMapping("/buscar")
    public Pagina<EmpresaResponse> buscar(
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String sector,
            @RequestParam(required = false) String provincia,
            @RequestParam(required = false) String estado,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "nombre") String sort) {
        return consultarUseCase.buscar(nombre, sector, provincia, estado, page, size, sort)
                .map(EmpresaResponse::desde);
    }

    @Operation(summary = "Republicar todas las empresas en Kafka",
            description = "Solo ADMIN. Publica un evento EmpresaActualizada por cada empresa, para que los "
                    + "demás servicios rellenen su copia local (carga inicial o servicio nuevo)")
    @ApiResponse(responseCode = "200", description = "Cuántas empresas se han publicado")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "403", description = "El usuario no es ADMIN")
    @PostMapping("/republicar")
    public Map<String, Integer> republicar() {
        return Map.of("empresasPublicadas", republicarUseCase.republicar());
    }
}
