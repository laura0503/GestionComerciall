package com.gestioncomercial.gestion_comercial.usuario.application.port.in;

import com.gestioncomercial.gestion_comercial.compartido.Pagina;
import com.gestioncomercial.gestion_comercial.usuario.domain.model.Rol;
import com.gestioncomercial.gestion_comercial.usuario.domain.model.Usuario;

// caso de uso: lo que un ADMIN puede hacer con los usuarios.
// "emailAdmin" es quien hace la petición: un ADMIN no puede quitarse a sí mismo el rol
// ni desactivarse (podría quedarse el sistema sin ningún administrador)
public interface GestionarUsuariosUseCase {

    Pagina<Usuario> listar(int pagina, int tamano, String ordenarPor);

    Usuario cambiarRol(Long id, Rol nuevoRol, String emailAdmin);

    Usuario desactivar(Long id, String emailAdmin);

    Usuario activar(Long id);
}
