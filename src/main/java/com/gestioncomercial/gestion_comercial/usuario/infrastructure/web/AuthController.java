package com.gestioncomercial.gestion_comercial.usuario.infrastructure.web;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.gestioncomercial.gestion_comercial.usuario.application.port.in.IniciarSesionUseCase;
import com.gestioncomercial.gestion_comercial.usuario.application.port.in.RegistrarUsuarioUseCase;
import com.gestioncomercial.gestion_comercial.usuario.infrastructure.web.dto.LoginRequest;
import com.gestioncomercial.gestion_comercial.usuario.infrastructure.web.dto.LoginResponse;
import com.gestioncomercial.gestion_comercial.usuario.infrastructure.web.dto.RegistroRequest;
import com.gestioncomercial.gestion_comercial.usuario.infrastructure.web.dto.UsuarioResponse;
import com.gestioncomercial.gestion_comercial.usuario.application.port.in.RenovarSesionUseCase;
import com.gestioncomercial.gestion_comercial.usuario.infrastructure.web.dto.RefreshRequest;

// adaptador de ENTRADA: traduce HTTP ⇄ casos de uso de usuarios
@Tag(name = "Autenticación", description = "Login y alta de usuarios")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    // depende de los puertos IN (interfaces), no de UsuarioService
    private final RegistrarUsuarioUseCase registrarUseCase;
    private final IniciarSesionUseCase iniciarSesionUseCase;
    private final RenovarSesionUseCase renovarSesionUseCase;

    public AuthController(RegistrarUsuarioUseCase registrarUseCase, IniciarSesionUseCase iniciarSesionUseCase,
            RenovarSesionUseCase renovarSesionUseCase) {
        this.registrarUseCase = registrarUseCase;
        this.iniciarSesionUseCase = iniciarSesionUseCase;
        this.renovarSesionUseCase = renovarSesionUseCase;
    }

    // POST /api/auth/registro → 201
    @Operation(summary = "Registrar un usuario",
            description = "Solo ADMIN. La contraseña se guarda cifrada con BCrypt")
    @ApiResponse(responseCode = "201", description = "Usuario creado")
    @ApiResponse(responseCode = "400", description = "Email no válido o contraseña de menos de 8 caracteres")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido")
    @ApiResponse(responseCode = "403", description = "El usuario no es ADMIN")
    @ApiResponse(responseCode = "409", description = "Ya existe un usuario con ese email")
    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse registrar(@Valid @RequestBody RegistroRequest request) {
        return UsuarioResponse.desde(registrarUseCase.registrar(request.email(), request.password(), request.rol()));
    }

    // POST /api/auth/login → 200 con el token
    @Operation(summary = "Iniciar sesión",
            description = "Devuelve el token JWT (dura 15 minutos: es el que se pega en Authorize) y un "
                    + "refreshToken (dura 7 días) para pedir tokens nuevos sin contraseña. No necesita token")
    @ApiResponse(responseCode = "200", description = "Login correcto: devuelve el token y el refreshToken")
    @ApiResponse(responseCode = "401", description = "Email o contraseña incorrectos")
    @ApiResponse(responseCode = "403", description = "El usuario está desactivado")
    @SecurityRequirements // sin candado en Swagger: no necesita token
    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest request) {
        return LoginResponse.desde(iniciarSesionUseCase.iniciarSesion(request.email(), request.password()));
    }

    // POST /api/auth/refresh → 200 con un token y un refreshToken NUEVOS
    @Operation(summary = "Renovar el token sin contraseña",
            description = "Cuerpo: { \"refreshToken\": \"...\" }. Devuelve un token nuevo y un refreshToken "
                    + "nuevo: el anterior ya no sirve (cada uno vale una sola vez). No necesita token")
    @ApiResponse(responseCode = "200", description = "Sesión renovada")
    @ApiResponse(responseCode = "401", description = "El refreshToken no existe, ya se usó o ha caducado")
    @ApiResponse(responseCode = "403", description = "El usuario está desactivado")
    @SecurityRequirements
    @PostMapping("/refresh")
    public LoginResponse renovar(@Valid @RequestBody RefreshRequest request) {
        return LoginResponse.desde(renovarSesionUseCase.renovar(request.refreshToken()));
    }

    // POST /api/auth/logout → 204: ese refreshToken deja de valer
    @Operation(summary = "Cerrar sesión",
            description = "Cuerpo: { \"refreshToken\": \"...\" }. Después ya no se puede renovar el token "
                    + "(el actual caduca en 15 minutos como mucho). No necesita token")
    @ApiResponse(responseCode = "204", description = "Sesión cerrada")
    @SecurityRequirements
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cerrarSesion(@Valid @RequestBody RefreshRequest request) {
        renovarSesionUseCase.cerrarSesion(request.refreshToken());
    }
}
