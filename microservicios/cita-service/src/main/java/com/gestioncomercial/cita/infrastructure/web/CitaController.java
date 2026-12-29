package com.gestioncomercial.cita.infrastructure.web;

import java.util.List;

import jakarta.validation.Valid;


import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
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
import com.gestioncomercial.cita.application.port.in.ModificarCitaUseCase;
import com.gestioncomercial.cita.application.port.in.RegistrarCitaUseCase;
import com.gestioncomercial.cita.infrastructure.web.dto.CitaRequest;
import com.gestioncomercial.cita.infrastructure.web.dto.CitaResponse;

// adaptador de ENTRADA: traduce HTTP ⇄ casos de uso
@Tag(name = "Citas", description = "Llamadas, reuniones, correos y tareas de cada cliente")
@RestController
@RequestMapping("/api")
public class CitaController {

    // depende de los puertos IN (interfaces), no de CitaService
    private final RegistrarCitaUseCase registrarUseCase;
    private final CompletarCitaUseCase completarUseCase;
    private final ConsultarCitasUseCase consultarUseCase;
    private final BorrarCitaUseCase borrarUseCase;
    private final ModificarCitaUseCase modificarUseCase;

    public CitaController(RegistrarCitaUseCase registrarUseCase,
            CompletarCitaUseCase completarUseCase,
            ConsultarCitasUseCase consultarUseCase,
            BorrarCitaUseCase borrarUseCase,
            ModificarCitaUseCase modificarUseCase) {
        this.registrarUseCase = registrarUseCase;
        this.completarUseCase = completarUseCase;
        this.consultarUseCase = consultarUseCase;
        this.borrarUseCase = borrarUseCase;
        this.modificarUseCase = modificarUseCase;
    }

    // POST /api/citas → 201
    @Operation(summary = "Registrar una cita",
            description = "El cliente tiene que existir (se comprueba en la copia local de clientes)")
    @ApiResponse(responseCode = "201", description = "Cita creada")
    @ApiResponse(responseCode = "400", description = "Faltan datos obligatorios o no existe el cliente")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @PostMapping("/citas")
    @ResponseStatus(HttpStatus.CREATED)
    public CitaResponse crear(@Valid @RequestBody CitaRequest request) {
        return CitaResponse.desde(registrarUseCase.registrar(
                request.tipo(), request.asunto(), request.descripcion(), request.fecha(), request.clienteId(),
                request.responsable()));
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

    // GET /api/clientes/1/citas
    @Operation(summary = "Citas de un cliente")
    @ApiResponse(responseCode = "200", description = "Citas del cliente")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @GetMapping("/clientes/{clienteId}/citas")
    public List<CitaResponse> porCliente(@PathVariable Long clienteId) {
        return consultarUseCase.listarPorCliente(clienteId).stream().map(CitaResponse::desde).toList();
    }

    // PUT /api/citas/5
    @Operation(summary = "Modificar una cita", description = "Cambia sus datos. Si está completada, lo sigue estando")
    @ApiResponse(responseCode = "200", description = "Cita modificada")
    @ApiResponse(responseCode = "400", description = "Faltan datos obligatorios o no existe el cliente")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "403", description = "El usuario es MONTADOR")
    @ApiResponse(responseCode = "404", description = "No existe la cita")
    @PutMapping("/citas/{id}")
    public CitaResponse modificar(@PathVariable Long id, @Valid @RequestBody CitaRequest request) {
        return CitaResponse.desde(modificarUseCase.modificar(id,
                request.tipo(), request.asunto(), request.descripcion(), request.fecha(), request.clienteId(),
                request.responsable()));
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

        // GET /api/citas?desde=2027-01-04&hasta=2027-01-10
    @Operation(summary = "Agenda: citas entre dos fechas", description = "Los dos días incluidos, ordenadas por fecha")
    @ApiResponse(responseCode = "200", description = "Citas de esos días")
    @ApiResponse(responseCode = "400", description = "Fechas no válidas")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @GetMapping("/citas")
    public List<CitaResponse> agenda(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return consultarUseCase.listarEntre(desde, hasta).stream().map(CitaResponse::desde).toList();
    }
}
