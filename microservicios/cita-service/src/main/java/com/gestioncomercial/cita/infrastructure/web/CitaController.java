package com.gestioncomercial.cita.infrastructure.web;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.gestioncomercial.cita.application.port.in.BorrarCitaUseCase;
import com.gestioncomercial.cita.application.port.in.CompletarCitaUseCase;
import com.gestioncomercial.cita.application.port.in.ConsultarCitasUseCase;
import com.gestioncomercial.cita.application.port.in.RegistrarCitaUseCase;
import com.gestioncomercial.cita.infrastructure.web.dto.CitaRequest;
import com.gestioncomercial.cita.infrastructure.web.dto.CitaResponse;

// adaptador de ENTRADA: traduce HTTP ⇄ casos de uso
@Tag(name = "Citas", description = "Llamadas, reuniones, correos y tareas de cada empresa")
@RestController
@RequestMapping("/api")
public class CitaController {

    // depende de los puertos IN (interfaces), no de CitaService
    private final RegistrarCitaUseCase registrarUseCase;
    private final CompletarCitaUseCase completarUseCase;
    private final ConsultarCitasUseCase consultarUseCase;
    private final BorrarCitaUseCase borrarUseCase;

    public CitaController(RegistrarCitaUseCase registrarUseCase,
            CompletarCitaUseCase completarUseCase,
            ConsultarCitasUseCase consultarUseCase,
            BorrarCitaUseCase borrarUseCase) {
        this.registrarUseCase = registrarUseCase;
        this.completarUseCase = completarUseCase;
        this.consultarUseCase = consultarUseCase;
        this.borrarUseCase = borrarUseCase;
    }

    // POST /api/citas → 201
    @Operation(summary = "Registrar una cita",
            description = "La empresa tiene que existir (se comprueba en la copia local de empresas)")
    @ApiResponse(responseCode = "201", description = "Cita creada")
    @ApiResponse(responseCode = "400", description = "Faltan datos obligatorios o no existe la empresa")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @PostMapping("/citas")
    @ResponseStatus(HttpStatus.CREATED)
    public CitaResponse crear(@Valid @RequestBody CitaRequest request) {
        return CitaResponse.desde(registrarUseCase.registrar(
                request.tipo(), request.asunto(), request.descripcion(), request.fecha(), request.empresaId()));
    }

    // GET /api/citas/5
    @Operation(summary = "Obtener una cita")
    @ApiResponse(responseCode = "200", description = "La cita")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "404", description = "No existe la cita")
    @GetMapping("/citas/{id}")
    public CitaResponse buscarPorId(@PathVariable Long id) {
        return CitaResponse.desde(consultarUseCase.buscarPorId(id));
    }

    // GET /api/citas/vencidas
    @Operation(summary = "Citas vencidas", description = "Pendientes cuya fecha ya ha pasado")
    @ApiResponse(responseCode = "200", description = "Citas vencidas")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @GetMapping("/citas/vencidas")
    public List<CitaResponse> vencidas() {
        return consultarUseCase.listarVencidas().stream().map(CitaResponse::desde).toList();
    }

    // GET /api/empresas/1/citas
    @Operation(summary = "Citas de una empresa")
    @ApiResponse(responseCode = "200", description = "Citas de la empresa")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @GetMapping("/empresas/{empresaId}/citas")
    public List<CitaResponse> porEmpresa(@PathVariable Long empresaId) {
        return consultarUseCase.listarPorEmpresa(empresaId).stream().map(CitaResponse::desde).toList();
    }

    // PATCH /api/citas/5/completar
    @Operation(summary = "Marcar una cita como completada")
    @ApiResponse(responseCode = "200", description = "Cita completada")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "404", description = "No existe la cita")
    @ApiResponse(responseCode = "409", description = "Ya estaba completada")
    @PatchMapping("/citas/{id}/completar")
    public CitaResponse completar(@PathVariable Long id) {
        return CitaResponse.desde(completarUseCase.completar(id));
    }

    // DELETE /api/citas/5 → 204
    @Operation(summary = "Eliminar una cita", description = "Solo ADMIN")
    @ApiResponse(responseCode = "204", description = "Cita eliminada")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "403", description = "El usuario no es ADMIN")
    @ApiResponse(responseCode = "404", description = "No existe la cita")
    @DeleteMapping("/citas/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void borrar(@PathVariable Long id) {
        borrarUseCase.borrar(id);
    }
}
