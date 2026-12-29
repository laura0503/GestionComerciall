package com.gestioncomercial.gestion_comercial.usuario.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.gestioncomercial.gestion_comercial.compartido.ConflictoException;
import com.gestioncomercial.gestion_comercial.usuario.application.port.out.CifradorPasswordPort;
import com.gestioncomercial.gestion_comercial.usuario.application.port.out.GeneradorTokenPort;
import com.gestioncomercial.gestion_comercial.usuario.application.port.out.UsuarioRepositoryPort;
import com.gestioncomercial.gestion_comercial.usuario.application.port.out.SesionesPort;
import com.gestioncomercial.gestion_comercial.usuario.application.service.UsuarioService;
import com.gestioncomercial.gestion_comercial.usuario.domain.exception.CredencialesInvalidasException;
import com.gestioncomercial.gestion_comercial.usuario.domain.exception.SesionNoValidaException;
import com.gestioncomercial.gestion_comercial.usuario.domain.exception.UsuarioDesactivadoException;
import com.gestioncomercial.gestion_comercial.usuario.domain.exception.UsuarioNoEncontradoException;
import com.gestioncomercial.gestion_comercial.usuario.domain.model.Rol;
import com.gestioncomercial.gestion_comercial.usuario.domain.model.Usuario;

// reglas de negocio de la gestión de usuarios (núcleo, sin base de datos: puertos simulados)
@ExtendWith(MockitoExtension.class)
class GestionUsuariosServiceTest {

    @Mock
    private UsuarioRepositoryPort usuarios;
    @Mock
    private CifradorPasswordPort cifrador;
    @Mock
    private GeneradorTokenPort generadorToken;
    @Mock
    private SesionesPort sesiones;

    @InjectMocks
    private UsuarioService usuarioService;

    private static final String ADMIN = "admin@cliente.com";

    private Usuario ana() {
        return new Usuario(2L, "ana@cliente.com", "CIFRADA", Rol.DISENADOR, true);
    }

    private Usuario elAdmin() {
        return new Usuario(1L, ADMIN, "CIFRADA", Rol.ADMIN, true);
    }

    private void guardarDevuelveLoMismo() {
        when(usuarios.guardar(any(Usuario.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    @Test
    @DisplayName("Un ADMIN puede hacer ADMIN a otro usuario")
    void cambiarRol() {
        when(usuarios.buscarPorId(2L)).thenReturn(Optional.of(ana()));
        guardarDevuelveLoMismo();

        Usuario resultado = usuarioService.cambiarRol(2L, Rol.ADMIN, ADMIN);

        assertEquals(Rol.ADMIN, resultado.getRol());
    }

    @Test
    @DisplayName("Un ADMIN NO puede quitarse a sí mismo el rol (409) y no se guarda nada")
    void noQuitarseElRolASiMismo() {
        when(usuarios.buscarPorId(1L)).thenReturn(Optional.of(elAdmin()));

        assertThrows(ConflictoException.class, () -> usuarioService.cambiarRol(1L, Rol.DISENADOR, ADMIN));
        verify(usuarios, never()).guardar(any());
    }

    @Test
    @DisplayName("Cambiar el rol de un usuario que no existe → 404")
    void cambiarRolInexistente() {
        when(usuarios.buscarPorId(99L)).thenReturn(Optional.empty());

        assertThrows(UsuarioNoEncontradoException.class, () -> usuarioService.cambiarRol(99L, Rol.ADMIN, ADMIN));
    }

    @Test
    @DisplayName("Desactivar a un usuario lo deja inactivo; activarlo lo devuelve")
    void desactivarYActivar() {
        when(usuarios.buscarPorId(2L)).thenReturn(Optional.of(ana()));
        guardarDevuelveLoMismo();

        assertFalse(usuarioService.desactivar(2L, ADMIN).isActivo());
        verify(sesiones).cerrarTodas(2L); // fuera de todas sus sesiones: ya no puede renovar el token
        assertTrue(usuarioService.activar(2L).isActivo());
    }

    @Test
    @DisplayName("Un ADMIN NO puede desactivarse a sí mismo (409)")
    void noDesactivarseASiMismo() {
        when(usuarios.buscarPorId(1L)).thenReturn(Optional.of(elAdmin()));

        assertThrows(ConflictoException.class, () -> usuarioService.desactivar(1L, "ADMIN@cliente.com"));
        verify(usuarios, never()).guardar(any());
    }

    @Test
    @DisplayName("Un usuario desactivado NO puede hacer login aunque su contraseña sea correcta (403)")
    void loginDesactivado() {
        Usuario desactivada = ana().desactivado();
        when(usuarios.buscarPorEmail("ana@cliente.com")).thenReturn(Optional.of(desactivada));
        when(cifrador.coincide("password123", "CIFRADA")).thenReturn(true);

        assertThrows(UsuarioDesactivadoException.class,
                () -> usuarioService.iniciarSesion("ana@cliente.com", "password123"));
        verify(generadorToken, never()).generar(any());
    }

    @Test
    @DisplayName("Cambiar mi contraseña con la actual correcta guarda la nueva cifrada")
    void cambiarPassword() {
        when(usuarios.buscarPorEmail("ana@cliente.com")).thenReturn(Optional.of(ana()));
        when(cifrador.coincide("vieja1234", "CIFRADA")).thenReturn(true);
        when(cifrador.cifrar("nueva1234")).thenReturn("NUEVA-CIFRADA");
        guardarDevuelveLoMismo();

        usuarioService.cambiarPassword("ana@cliente.com", "vieja1234", "nueva1234");

        verify(usuarios).guardar(org.mockito.ArgumentMatchers.argThat(
                u -> u.getPasswordCifrada().equals("NUEVA-CIFRADA")));
        verify(sesiones).cerrarTodas(2L); // al cambiar la contraseña se cierran todas sus sesiones
    }

    @Test
    @DisplayName("Cambiar mi contraseña con la actual INCORRECTA → 401 y no se guarda")
    void cambiarPasswordActualIncorrecta() {
        when(usuarios.buscarPorEmail("ana@cliente.com")).thenReturn(Optional.of(ana()));
        when(cifrador.coincide("mal", "CIFRADA")).thenReturn(false);

        assertThrows(CredencialesInvalidasException.class,
                () -> usuarioService.cambiarPassword("ana@cliente.com", "mal", "nueva1234"));
        verify(usuarios, never()).guardar(any());
    }

    @Test
    @DisplayName("Cambiar mi contraseña por una de menos de 8 caracteres → 400")
    void cambiarPasswordCorta() {
        when(usuarios.buscarPorEmail("ana@cliente.com")).thenReturn(Optional.of(ana()));
        when(cifrador.coincide("vieja1234", "CIFRADA")).thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> usuarioService.cambiarPassword("ana@cliente.com", "vieja1234", "corta"));
        verify(usuarios, never()).guardar(any());
    }

    // ---------- refresh tokens ----------

    @Test
    @DisplayName("Login correcto devuelve el token Y un refresh token")
    void loginDevuelveRefresh() {
        when(usuarios.buscarPorEmail("ana@cliente.com")).thenReturn(Optional.of(ana()));
        when(cifrador.coincide("password123", "CIFRADA")).thenReturn(true);
        when(generadorToken.generar(any())).thenReturn("JWT");
        when(sesiones.abrir(2L)).thenReturn("REFRESH");

        var sesion = usuarioService.iniciarSesion("ana@cliente.com", "password123");

        assertEquals("JWT", sesion.token());
        assertEquals("REFRESH", sesion.refreshToken());
    }

    @Test
    @DisplayName("Renovar con un refresh token válido da un token y un refresh NUEVOS")
    void renovar() {
        when(sesiones.consumir("REFRESH-VIEJO")).thenReturn(Optional.of(2L));
        when(usuarios.buscarPorId(2L)).thenReturn(Optional.of(ana()));
        when(generadorToken.generar(any())).thenReturn("JWT-NUEVO");
        when(sesiones.abrir(2L)).thenReturn("REFRESH-NUEVO");

        var sesion = usuarioService.renovar("REFRESH-VIEJO");

        assertEquals("JWT-NUEVO", sesion.token());
        assertEquals("REFRESH-NUEVO", sesion.refreshToken());
    }

    @Test
    @DisplayName("Renovar con un refresh token no válido, gastado o caducado → 401")
    void renovarNoValido() {
        when(sesiones.consumir("MALO")).thenReturn(Optional.empty());

        assertThrows(SesionNoValidaException.class, () -> usuarioService.renovar("MALO"));
        verify(generadorToken, never()).generar(any());
    }

    @Test
    @DisplayName("Renovar la sesión de un usuario desactivado → 403")
    void renovarDesactivado() {
        when(sesiones.consumir("REFRESH")).thenReturn(Optional.of(2L));
        when(usuarios.buscarPorId(2L)).thenReturn(Optional.of(ana().desactivado()));

        assertThrows(UsuarioDesactivadoException.class, () -> usuarioService.renovar("REFRESH"));
        verify(generadorToken, never()).generar(any());
    }
}
