package com.gestioncomercial.gestion_comercial.usuario.infrastructure.web;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.gestioncomercial.gestion_comercial.compartido.Pagina;
import com.gestioncomercial.gestion_comercial.usuario.application.port.in.CambiarPasswordUseCase;
import com.gestioncomercial.gestion_comercial.usuario.application.port.in.ConsultarEquipoUseCase;
import com.gestioncomercial.gestion_comercial.usuario.application.port.in.GestionarUsuariosUseCase;
import com.gestioncomercial.gestion_comercial.usuario.infrastructure.web.dto.CambioPasswordRequest;
import com.gestioncomercial.gestion_comercial.usuario.infrastructure.web.dto.CambioRolRequest;
import com.gestioncomercial.gestion_comercial.usuario.infrastructure.web.dto.PersonaEquipoResponse;
import com.gestioncomercial.gestion_comercial.usuario.infrastructure.web.dto.UsuarioResponse;

// adaptador de ENTRADA: gestión de usuarios. Todo es solo ADMIN (SecurityConfig),
// menos /yo/password (cada usuario cambia SU contraseña) y /equipo (también DISENADOR)
@Tag(name = "Usuarios", description = "Gestión de usuarios (ADMIN) y cambio de la propia contraseña")
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final GestionarUsuariosUseCase gestionarUseCase;
    private final CambiarPasswordUseCase cambiarPasswordUseCase;
    private final ConsultarEquipoUseCase equipoUseCase;

    public UsuarioController(GestionarUsuariosUseCase gestionarUseCase, CambiarPasswordUseCase cambiarPasswordUseCase,
            ConsultarEquipoUseCase equipoUseCase) {
        this.gestionarUseCase = gestionarUseCase;
        this.cambiarPasswordUseCase = cambiarPasswordUseCase;
        this.equipoUseCase = equipoUseCase;
    }

    @Operation(summary = "Listar usuarios (paginado)",
            description = "Solo ADMIN. Parámetros opcionales: page (0), size (20, máximo 100) y sort (email)")
    @ApiResponse(responseCode = "200", description = "Página de usuarios (sin contraseñas)")
    @ApiResponse(responseCode = "400", description = "page, size o sort no válidos")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "403", description = "El usuario no es ADMIN")
    @GetMapping
    public Pagina<UsuarioResponse> listar(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "email") String sort) {
        return gestionarUseCase.listar(page, size, sort).map(UsuarioResponse::desde);
    }

    @Operation(summary = "El equipo, para asignar citas",
            description = "ADMIN o DISENADOR. Solo el email y el rol de los usuarios activos")
    @ApiResponse(responseCode = "200", description = "Usuarios activos, por orden de email")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "403", description = "El usuario es MONTADOR")
    @GetMapping("/equipo")
    public List<PersonaEquipoResponse> equipo() {
        return equipoUseCase.listarActivos().stream().map(PersonaEquipoResponse::desde).toList();
    }

    // @AuthenticationPrincipal Jwt: el token de quien hace la petición. Su "subject" es el email
    @Operation(summary = "Cambiar el rol de un usuario",
            description = "Solo ADMIN. Cuerpo: { \"rol\": \"ADMIN\" } { \"rol\": \"DISENADOR\" } o { \"rol\": \"MONTADOR\" }. "
                    + "Un ADMIN no puede quitarse a sí mismo el rol")
    @ApiResponse(responseCode = "200", description = "Rol cambiado")
    @ApiResponse(responseCode = "400", description = "Rol vacío o que no existe")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "403", description = "El usuario no es ADMIN")
    @ApiResponse(responseCode = "404", description = "No existe el usuario")
    @ApiResponse(responseCode = "409", description = "Un ADMIN intenta quitarse a sí mismo el rol")
    @PatchMapping("/{id}/rol")
    public UsuarioResponse cambiarRol(@PathVariable Long id, @Valid @RequestBody CambioRolRequest cambio,
            @AuthenticationPrincipal Jwt admin) {
        return UsuarioResponse.desde(gestionarUseCase.cambiarRol(id, cambio.rol(), admin.getSubject()));
    }

    @Operation(summary = "Desactivar un usuario",
            description = "Solo ADMIN. Ya no podrá hacer login, pero no se borra (se conserva el historial). "
                    + "Un ADMIN no puede desactivarse a sí mismo")
    @ApiResponse(responseCode = "200", description = "Usuario desactivado")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "403", description = "El usuario no es ADMIN")
    @ApiResponse(responseCode = "404", description = "No existe el usuario")
    @ApiResponse(responseCode = "409", description = "Un ADMIN intenta desactivarse a sí mismo")
    @PatchMapping("/{id}/desactivar")
    public UsuarioResponse desactivar(@PathVariable Long id, @AuthenticationPrincipal Jwt admin) {
        return UsuarioResponse.desde(gestionarUseCase.desactivar(id, admin.getSubject()));
    }

    @Operation(summary = "Volver a activar un usuario", description = "Solo ADMIN")
    @ApiResponse(responseCode = "200", description = "Usuario activado")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "403", description = "El usuario no es ADMIN")
    @ApiResponse(responseCode = "404", description = "No existe el usuario")
    @PatchMapping("/{id}/activar")
    public UsuarioResponse activar(@PathVariable Long id) {
        return UsuarioResponse.desde(gestionarUseCase.activar(id));
    }

    @Operation(summary = "Cambiar mi contraseña",
            description = "Cualquier usuario. Cuerpo: { \"actual\": \"...\", \"nueva\": \"...\" }. "
                    + "La nueva debe tener al menos 8 caracteres")
    @ApiResponse(responseCode = "204", description = "Contraseña cambiada")
    @ApiResponse(responseCode = "400", description = "La nueva tiene menos de 8 caracteres")
    @ApiResponse(responseCode = "401", description = "Sin token, o la contraseña actual no es correcta")
    @PatchMapping("/yo/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cambiarMiPassword(@Valid @RequestBody CambioPasswordRequest cambio, @AuthenticationPrincipal Jwt yo) {
        cambiarPasswordUseCase.cambiarPassword(yo.getSubject(), cambio.actual(), cambio.nueva());
    }
}
