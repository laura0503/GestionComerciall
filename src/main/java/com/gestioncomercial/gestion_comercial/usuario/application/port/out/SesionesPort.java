package com.gestioncomercial.gestion_comercial.usuario.application.port.out;

import java.util.Optional;

// las SESIONES abiertas (refresh tokens). El núcleo solo pide "abre / renueva / cierra":
// cómo se genera el refresh token, cómo se guarda (cifrado) y cuándo caduca es cosa del adaptador
public interface SesionesPort {

    // abre una sesión para el usuario y devuelve su refresh token (el texto que recibe el cliente)
    String abrir(Long usuarioId);

    // si el refresh token es válido y no ha caducado: lo GASTA (ya no vale) y dice de quién era.
    // Si no: vacío. Cada refresh token sirve UNA sola vez (al renovar se entrega otro nuevo)
    Optional<Long> consumir(String refreshToken);

    // logout: ese refresh token deja de valer
    void cerrar(String refreshToken);

    // cierra TODAS las sesiones del usuario (al desactivarlo o al cambiar su contraseña)
    void cerrarTodas(Long usuarioId);
}
