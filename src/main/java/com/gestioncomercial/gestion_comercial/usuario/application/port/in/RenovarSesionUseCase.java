package com.gestioncomercial.gestion_comercial.usuario.application.port.in;

// renovar la sesión SIN contraseña (con el refresh token) y cerrarla (logout)
public interface RenovarSesionUseCase {

    // devuelve un access token NUEVO y también un refresh token NUEVO (el anterior ya no vale)
    Sesion renovar(String refreshToken);

    void cerrarSesion(String refreshToken);
}
