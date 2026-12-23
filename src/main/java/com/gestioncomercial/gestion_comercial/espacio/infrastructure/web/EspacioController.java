package com.gestioncomercial.gestion_comercial.espacio.infrastructure.web;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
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

import com.gestioncomercial.gestion_comercial.espacio.application.port.in.ActualizarEspacioUseCase;
import com.gestioncomercial.gestion_comercial.espacio.application.port.in.BorrarEspacioUseCase;
import com.gestioncomercial.gestion_comercial.espacio.application.port.in.ConsultarEspaciosUseCase;
import com.gestioncomercial.gestion_comercial.espacio.application.port.in.CrearEspacioUseCase;
import com.gestioncomercial.gestion_comercial.espacio.infrastructure.web.dto.EspacioRequest;
import com.gestioncomercial.gestion_comercial.espacio.infrastructure.web.dto.EspacioResponse;

// adaptador de ENTRADA. Las URLs cuelgan del proyecto: el gateway ya las manda al monolito
@Tag(name = "Espacios", description = "Lo que se decora en un proyecto: el salón, un dormitorio, el local...")
@RestController
@RequestMapping("/api/proyectos/{proyectoId}/espacios")
public class EspacioController {

    private final CrearEspacioUseCase crearUseCase;
    private final ConsultarEspaciosUseCase consultarUseCase;
    private final ActualizarEspacioUseCase actualizarUseCase;
    private final BorrarEspacioUseCase borrarUseCase;

    public EspacioController(CrearEspacioUseCase crearUseCase, ConsultarEspaciosUseCase consultarUseCase,
            ActualizarEspacioUseCase actualizarUseCase, BorrarEspacioUseCase borrarUseCase) {
        this.crearUseCase = crearUseCase;
        this.consultarUseCase = consultarUseCase;
        this.actualizarUseCase = actualizarUseCase;
        this.borrarUseCase = borrarUseCase;
    }

    @Operation(summary = "Espacios de un proyecto", description = "En el orden en que se añadieron")
    @ApiResponse(responseCode = "200", description = "Lista de espacios (puede estar vacía)")
    @ApiResponse(responseCode = "404", description = "No existe el proyecto")
    @GetMapping
    public List<EspacioResponse> listar(@PathVariable Long proyectoId) {
        return consultarUseCase.listar(proyectoId).stream().map(EspacioResponse::desde).toList();
    }

    @Operation(summary = "Añadir un espacio al proyecto",
            description = "Colores opcionales (los 4 o ninguno, formato #a1b2c3): sin ellos, los de por defecto")
    @ApiResponse(responseCode = "201", description = "Espacio creado")
    @ApiResponse(responseCode = "400", description = "Tipo vacío o que no existe, o un color mal escrito")
    @ApiResponse(responseCode = "404", description = "No existe el proyecto")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EspacioResponse crear(@PathVariable Long proyectoId, @Valid @RequestBody EspacioRequest request) {
        return EspacioResponse.desde(crearUseCase.crear(proyectoId, request.aDatos()));
    }

    @Operation(summary = "Cambiar un espacio", description = "Sin colores, se quedan los que tenía")
    @ApiResponse(responseCode = "200", description = "Espacio cambiado")
    @ApiResponse(responseCode = "400", description = "Tipo vacío o que no existe, o un color mal escrito")
    @ApiResponse(responseCode = "404", description = "No existe el espacio en ese proyecto")
    @PutMapping("/{espacioId}")
    public EspacioResponse actualizar(@PathVariable Long proyectoId, @PathVariable Long espacioId,
            @Valid @RequestBody EspacioRequest request) {
        return EspacioResponse.desde(actualizarUseCase.actualizar(proyectoId, espacioId, request.aDatos()));
    }

    @Operation(summary = "Quitar un espacio del proyecto", description = "Solo ADMIN (como todos los DELETE)")
    @ApiResponse(responseCode = "204", description = "Espacio eliminado")
    @ApiResponse(responseCode = "403", description = "El usuario no es ADMIN")
    @ApiResponse(responseCode = "404", description = "No existe el espacio en ese proyecto")
    @DeleteMapping("/{espacioId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void borrar(@PathVariable Long proyectoId, @PathVariable Long espacioId) {
        borrarUseCase.borrar(proyectoId, espacioId);
    }
}
