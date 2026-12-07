package com.gestioncomercial.gestion_comercial.usuario.application.port.in;

// caso de uso: cada usuario cambia SU contraseña (tiene que saber la actual)
public interface CambiarPasswordUseCase {

    void cambiarPassword(String email, String passwordActual, String passwordNueva);
}
