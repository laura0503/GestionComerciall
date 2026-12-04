package com.gestioncomercial.gestion_comercial.usuario.infrastructure.web;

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

// adaptador de ENTRADA: traduce HTTP ⇄ casos de uso de usuarios
@Tag(name = "Autenticación", description = "Login y alta de usuarios")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    // depende de los puertos IN (interfaces), no de UsuarioService
    private final RegistrarUsuarioUseCase registrarUseCase;
    private final IniciarSesionUseCase iniciarSesionUseCase;

    public AuthController(RegistrarUsuarioUseCase registrarUseCase, IniciarSesionUseCase iniciarSesionUseCase) {
        this.registrarUseCase = registrarUseCase;
        this.iniciarSesionUseCase = iniciarSesionUseCase;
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
    public UsuarioResponse registrar(@RequestBody RegistroRequest request) {
        return UsuarioResponse.desde(registrarUseCase.registrar(request.email(), request.password(), request.rol()));
    }

    // POST /api/auth/login → 200 con el token
    @Operation(summary = "Iniciar sesión",
            description = "Devuelve el token JWT que hay que pegar en Authorize. No necesita token")
    @ApiResponse(responseCode = "200", description = "Login correcto: devuelve el token")
    @ApiResponse(responseCode = "401", description = "Email o contraseña incorrectos")
    @SecurityRequirements // sin candado en Swagger: no necesita token
    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest request) {
        return LoginResponse.desde(iniciarSesionUseCase.iniciarSesion(request.email(), request.password()));
    }
}
