package com.gestioncomercial.gestion_comercial.usuario.application.port.in;

import com.gestioncomercial.gestion_comercial.usuario.domain.model.Rol;

// lo que devuelve el login (y la renovación):
//   token        → el access token (JWT): se envía en cada petición. Dura muy poco
//   refreshToken → sirve SOLO para pedir un token nuevo sin escribir la contraseña. Dura días
public record Sesion(String token, String refreshToken, String email, Rol rol) {
}
