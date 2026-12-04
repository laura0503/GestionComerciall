package com.gestioncomercial.actividad.infrastructure.web;

import java.util.List;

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

import com.gestioncomercial.actividad.application.port.in.BorrarActividadUseCase;
import com.gestioncomercial.actividad.application.port.in.CompletarActividadUseCase;
import com.gestioncomercial.actividad.application.port.in.ConsultarActividadesUseCase;
import com.gestioncomercial.actividad.application.port.in.RegistrarActividadUseCase;
import com.gestioncomercial.actividad.infrastructure.web.dto.ActividadRequest;
import com.gestioncomercial.actividad.infrastructure.web.dto.ActividadResponse;

// adaptador de ENTRADA: traduce HTTP ⇄ casos de uso
@Tag(name = "Actividades", description = "Llamadas, reuniones, correos y tareas de cada empresa")
@RestController
@RequestMapping("/api")
public class ActividadController {

    // depende de los puertos IN (interfaces), no de ActividadService
    private final RegistrarActividadUseCase registrarUseCase;
    private final CompletarActividadUseCase completarUseCase;
    private final ConsultarActividadesUseCase consultarUseCase;
    private final BorrarActividadUseCase borrarUseCase;

    public ActividadController(RegistrarActividadUseCase registrarUseCase,
            CompletarActividadUseCase completarUseCase,
            ConsultarActividadesUseCase consultarUseCase,
            BorrarActividadUseCase borrarUseCase) {
        this.registrarUseCase = registrarUseCase;
        this.completarUseCase = completarUseCase;
        this.consultarUseCase = consultarUseCase;
        this.borrarUseCase = borrarUseCase;
    }

    // POST /api/actividades → 201
    @Operation(summary = "Registrar una actividad",
            description = "La empresa tiene que existir en empresa-service")
    @ApiResponse(responseCode = "201", description = "Actividad creada")
    @ApiResponse(responseCode = "400", description = "Faltan datos obligatorios o no existe la empresa")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "503", description = "empresa-service no responde")
    @PostMapping("/actividades")
    @ResponseStatus(HttpStatus.CREATED)
    public ActividadResponse crear(@RequestBody ActividadRequest request) {
        return ActividadResponse.desde(registrarUseCase.registrar(
                request.tipo(), request.asunto(), request.descripcion(), request.fecha(), request.empresaId()));
    }

    // GET /api/actividades/5
    @Operation(summary = "Obtener una actividad")
    @ApiResponse(responseCode = "200", description = "La actividad")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "404", description = "No existe la actividad")
    @GetMapping("/actividades/{id}")
    public ActividadResponse buscarPorId(@PathVariable Long id) {
        return ActividadResponse.desde(consultarUseCase.buscarPorId(id));
    }

    // GET /api/actividades/vencidas
    @Operation(summary = "Actividades vencidas", description = "Pendientes cuya fecha ya ha pasado")
    @ApiResponse(responseCode = "200", description = "Actividades vencidas")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @GetMapping("/actividades/vencidas")
    public List<ActividadResponse> vencidas() {
        return consultarUseCase.listarVencidas().stream().map(ActividadResponse::desde).toList();
    }

    // GET /api/empresas/1/actividades
    @Operation(summary = "Actividades de una empresa")
    @ApiResponse(responseCode = "200", description = "Actividades de la empresa")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @GetMapping("/empresas/{empresaId}/actividades")
    public List<ActividadResponse> porEmpresa(@PathVariable Long empresaId) {
        return consultarUseCase.listarPorEmpresa(empresaId).stream().map(ActividadResponse::desde).toList();
    }

    // PATCH /api/actividades/5/completar
    @Operation(summary = "Marcar una actividad como completada")
    @ApiResponse(responseCode = "200", description = "Actividad completada")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "404", description = "No existe la actividad")
    @ApiResponse(responseCode = "409", description = "Ya estaba completada")
    @PatchMapping("/actividades/{id}/completar")
    public ActividadResponse completar(@PathVariable Long id) {
        return ActividadResponse.desde(completarUseCase.completar(id));
    }

    // DELETE /api/actividades/5 → 204
    @Operation(summary = "Eliminar una actividad", description = "Solo ADMIN")
    @ApiResponse(responseCode = "204", description = "Actividad eliminada")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "403", description = "El usuario no es ADMIN")
    @ApiResponse(responseCode = "404", description = "No existe la actividad")
    @DeleteMapping("/actividades/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void borrar(@PathVariable Long id) {
        borrarUseCase.borrar(id);
    }
}
