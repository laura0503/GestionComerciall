package com.gestioncomercial.gestion_comercial.oportunidad.infrastructure.web;

import java.util.List;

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
import com.gestioncomercial.gestion_comercial.oportunidad.application.port.in.ActualizarOportunidadUseCase;
import com.gestioncomercial.gestion_comercial.oportunidad.application.port.in.BorrarOportunidadUseCase;
import com.gestioncomercial.gestion_comercial.oportunidad.application.port.in.CambiarFaseUseCase;
import com.gestioncomercial.gestion_comercial.oportunidad.application.port.in.ConsultarOportunidadesUseCase;
import com.gestioncomercial.gestion_comercial.oportunidad.application.port.in.CrearOportunidadUseCase;
import com.gestioncomercial.gestion_comercial.oportunidad.application.port.in.OportunidadDetalle;
import com.gestioncomercial.gestion_comercial.oportunidad.domain.model.Fase;
import com.gestioncomercial.gestion_comercial.oportunidad.infrastructure.web.dto.CambioFaseRequest;
import com.gestioncomercial.gestion_comercial.oportunidad.infrastructure.web.dto.OportunidadRequest;
import com.gestioncomercial.gestion_comercial.oportunidad.infrastructure.web.dto.OportunidadResponse;

// adaptador de ENTRADA: traduce HTTP ⇄ casos de uso. Las URLs son las mismas de siempre
@Tag(name = "Oportunidades", description = "Oportunidades de venta y su embudo comercial")
@RestController
@RequestMapping("/api")
public class OportunidadController {

    private final CrearOportunidadUseCase crearUseCase;
    private final ConsultarOportunidadesUseCase consultarUseCase;
    private final ActualizarOportunidadUseCase actualizarUseCase;
    private final CambiarFaseUseCase cambiarFaseUseCase;
    private final BorrarOportunidadUseCase borrarUseCase;

    public OportunidadController(CrearOportunidadUseCase crearUseCase,
            ConsultarOportunidadesUseCase consultarUseCase, ActualizarOportunidadUseCase actualizarUseCase,
            CambiarFaseUseCase cambiarFaseUseCase, BorrarOportunidadUseCase borrarUseCase) {
        this.crearUseCase = crearUseCase;
        this.consultarUseCase = consultarUseCase;
        this.actualizarUseCase = actualizarUseCase;
        this.cambiarFaseUseCase = cambiarFaseUseCase;
        this.borrarUseCase = borrarUseCase;
    }

    // /api/oportunidades → de todas las fases; ?fase=PROPUESTA → filtradas.
    // Paginado: ?page=0&size=20&sort=id (los tres son opcionales)
    @Operation(summary = "Listar oportunidades (paginado)",
            description = "Filtro opcional ?fase=PROPUESTA. Paginación opcional: page (0), size (20, "
                    + "máximo 100) y sort (id)")
    @ApiResponse(responseCode = "200", description = "Página de oportunidades")
    @ApiResponse(responseCode = "400", description = "Fase, page, size o sort no válidos")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @GetMapping("/oportunidades")
    public Pagina<OportunidadResponse> listar(
            @RequestParam(required = false) Fase fase,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id") String sort) {
        return consultarUseCase.listar(fase, page, size, sort).map(OportunidadResponse::desde);
    }

    @Operation(summary = "Obtener una oportunidad")
    @ApiResponse(responseCode = "200", description = "La oportunidad, con los nombres de su empresa y su "
            + "contacto")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "404", description = "No existe la oportunidad")
    @GetMapping("/oportunidades/{id}")
    public OportunidadResponse buscarPorId(@PathVariable Long id) {
        return OportunidadResponse.desde(consultarUseCase.buscarPorId(id));
    }

    // oportunidades de una empresa: /api/empresas/1/oportunidades
    @Operation(summary = "Oportunidades de una empresa", description = "Lista completa, sin paginar")
    @ApiResponse(responseCode = "200", description = "Oportunidades de la empresa")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "404", description = "No existe la empresa")
    @GetMapping("/empresas/{empresaId}/oportunidades")
    public List<OportunidadResponse> listarPorEmpresa(@PathVariable Long empresaId) {
        return aResponse(consultarUseCase.listarPorEmpresa(empresaId));
    }

    @Operation(summary = "Registrar una oportunidad",
            description = "El contacto, si se indica, tiene que ser de la misma empresa")
    @ApiResponse(responseCode = "201", description = "Oportunidad creada")
    @ApiResponse(responseCode = "400", description = "Datos no válidos o el contacto es de otra empresa")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "404", description = "No existe la empresa o el contacto")
    @ApiResponse(responseCode = "503", description = "empresa-service no responde")
    @PostMapping("/oportunidades")
    @ResponseStatus(HttpStatus.CREATED)
    public OportunidadResponse crear(@RequestBody OportunidadRequest oportunidad) {
        return OportunidadResponse.desde(crearUseCase.crear(oportunidad.aDatos()));
    }

    @Operation(summary = "Actualizar una oportunidad")
    @ApiResponse(responseCode = "200", description = "Oportunidad actualizada")
    @ApiResponse(responseCode = "400", description = "Datos no válidos o el contacto es de otra empresa")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "404", description = "No existe la oportunidad, la empresa o el contacto")
    @PutMapping("/oportunidades/{id}")
    public OportunidadResponse actualizar(@PathVariable Long id, @RequestBody OportunidadRequest oportunidad) {
        return OportunidadResponse.desde(actualizarUseCase.actualizar(id, oportunidad.aDatos()));
    }

    // cambia solo la fase: PATCH /api/oportunidades/1/fase con { "fase": "NEGOCIACION" }
    @Operation(summary = "Mover la oportunidad a otra fase",
            description = "Cuerpo: { \"fase\": \"NEGOCIACION\" }")
    @ApiResponse(responseCode = "200", description = "Fase cambiada")
    @ApiResponse(responseCode = "400", description = "Fase vacía o que no existe")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "404", description = "No existe la oportunidad")
    @PatchMapping("/oportunidades/{id}/fase")
    public OportunidadResponse cambiarFase(@PathVariable Long id, @RequestBody CambioFaseRequest cambio) {
        return OportunidadResponse.desde(cambiarFaseUseCase.cambiarFase(id, cambio.fase()));
    }

    @Operation(summary = "Eliminar una oportunidad", description = "Solo ADMIN")
    @ApiResponse(responseCode = "204", description = "Oportunidad eliminada")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "403", description = "El usuario no es ADMIN")
    @ApiResponse(responseCode = "404", description = "No existe la oportunidad")
    @DeleteMapping("/oportunidades/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void borrar(@PathVariable Long id) {
        borrarUseCase.borrar(id);
    }

    private List<OportunidadResponse> aResponse(List<OportunidadDetalle> detalles) {
        return detalles.stream().map(OportunidadResponse::desde).toList();
    }
}
