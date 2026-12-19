package com.gestioncomercial.gestion_comercial.usuario.infrastructure.web.dto;

import com.gestioncomercial.gestion_comercial.usuario.application.port.in.Sesion;
import com.gestioncomercial.gestion_comercial.usuario.domain.model.Rol;

// lo que devolvemos al hacer login o al renovar:
//   token        → el JWT para llamar a la API (dura 15 minutos)
//   refreshToken → para pedir un token nuevo SIN contraseña (dura 7 días, sirve una sola vez)
public record LoginResponse(String token, String refreshToken, String email, Rol rol) {

    public static LoginResponse desde(Sesion sesion) {
        return new LoginResponse(sesion.token(), sesion.refreshToken(), sesion.email(), sesion.rol());
    }
}
