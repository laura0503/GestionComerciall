package com.gestioncomercial.gestion_comercial.usuario.application.service;

import java.util.List;
import java.util.Set;

import com.gestioncomercial.gestion_comercial.compartido.ConflictoException;
import com.gestioncomercial.gestion_comercial.usuario.application.port.in.RenovarSesionUseCase;
import com.gestioncomercial.gestion_comercial.usuario.application.port.out.SesionesPort;
import com.gestioncomercial.gestion_comercial.usuario.domain.exception.SesionNoValidaException;
import com.gestioncomercial.gestion_comercial.compartido.Pagina;
import com.gestioncomercial.gestion_comercial.usuario.application.port.in.CambiarPasswordUseCase;
import com.gestioncomercial.gestion_comercial.usuario.application.port.in.ConsultarEquipoUseCase;
import com.gestioncomercial.gestion_comercial.usuario.application.port.in.GestionarUsuariosUseCase;
import com.gestioncomercial.gestion_comercial.usuario.domain.exception.UsuarioDesactivadoException;
import com.gestioncomercial.gestion_comercial.usuario.domain.exception.UsuarioNoEncontradoException;
import com.gestioncomercial.gestion_comercial.usuario.application.port.in.IniciarSesionUseCase;
import com.gestioncomercial.gestion_comercial.usuario.application.port.in.RegistrarUsuarioUseCase;
import com.gestioncomercial.gestion_comercial.usuario.application.port.out.GeneradorTokenPort;
import com.gestioncomercial.gestion_comercial.usuario.application.port.out.UsuarioRepositoryPort;
import com.gestioncomercial.gestion_comercial.usuario.domain.exception.CredencialesInvalidasException;
import com.gestioncomercial.gestion_comercial.usuario.domain.model.Rol;
import com.gestioncomercial.gestion_comercial.usuario.domain.model.Usuario;
import com.gestioncomercial.gestion_comercial.usuario.application.port.out.CifradorPasswordPort;
import com.gestioncomercial.gestion_comercial.usuario.application.port.in.Sesion;

//Incluye los 2 casos de uso  tanto out como in
// SIN @Service: el núcleo no conoce Spring (se registra en UsuarioConfig)
public class UsuarioService implements RegistrarUsuarioUseCase, IniciarSesionUseCase, GestionarUsuariosUseCase,
        CambiarPasswordUseCase, RenovarSesionUseCase, ConsultarEquipoUseCase {

    // campos por los que se puede ordenar el listado (como en contactos y proyectos)
    private static final Set<String> CAMPOS_ORDENABLES = Set.of("id", "email", "rol", "activo");

    private final UsuarioRepositoryPort usuarioRepositoryPort;
    private final CifradorPasswordPort cifradorPasswordPort;
    private final GeneradorTokenPort generadorToken;
    private final SesionesPort sesiones;

    public UsuarioService(UsuarioRepositoryPort usuarioRepository, CifradorPasswordPort cifrador,
            GeneradorTokenPort generadorToken, SesionesPort sesiones) {
        this.usuarioRepositoryPort = usuarioRepository;
        this.cifradorPasswordPort = cifrador;
        this.generadorToken = generadorToken;
        this.sesiones = sesiones;
    }

    @Override
    public Usuario registrar(String email, String password, Rol rol) {

        Usuario.validarPassword(password);

        Usuario usuario = Usuario.nuevo(email, cifradorPasswordPort.cifrar(password), rol);

        if (usuarioRepositoryPort.existePorEmail(usuario.getEmail())) {
            throw new ConflictoException("Ya existe un usuario con el email " + usuario.getEmail());
        }

        return usuarioRepositoryPort.guardar(usuario);
    }

    @Override
    public Sesion iniciarSesion(String email, String password) {

        if (email == null || password == null) {
            throw new CredencialesInvalidasException();
        }

        // busca al usuario y compeurba la contraseña y si uno de los dso falals salta
        // exception
        Usuario usuario = usuarioRepositoryPort.buscarPorEmail(email.trim().toLowerCase())
                .filter(u -> cifradorPasswordPort.coincide(password, u.getPasswordCifrada()))
                .orElseThrow(CredencialesInvalidasException::new);
        // la contraseña es correcta, pero un ADMIN le ha quitado el acceso → 403
        if (!usuario.isActivo()) {
            throw new UsuarioDesactivadoException();
        }
        return sesionPara(usuario);
    }

    // ---------- gestión de usuarios (solo ADMIN) ----------

    @Override
    public Pagina<Usuario> listar(int pagina, int tamano, String ordenarPor) {
        Pagina.validar(pagina, tamano, ordenarPor, CAMPOS_ORDENABLES); // 400 si algo no cuadra
        return usuarioRepositoryPort.buscarTodos(pagina, tamano, ordenarPor);
    }

    @Override
    public Usuario cambiarRol(Long id, Rol nuevoRol, String emailAdmin) {
        Usuario usuario = obtener(id); // 404 si no existe
        // un ADMIN no puede quitarse a sí mismo el rol: el sistema podría quedarse sin administradores
        if (esElMismo(usuario, emailAdmin) && nuevoRol != Rol.ADMIN) {
            throw new ConflictoException("No puedes quitarte a ti mismo el rol de ADMIN");
        }
        return usuarioRepositoryPort.guardar(usuario.conRol(nuevoRol));
    }

    @Override
    public Usuario desactivar(Long id, String emailAdmin) {
        Usuario usuario = obtener(id);
        if (esElMismo(usuario, emailAdmin)) {
            throw new ConflictoException("No puedes desactivarte a ti mismo");
        }
        Usuario desactivado = usuarioRepositoryPort.guardar(usuario.desactivado());
        // fuera de todas sus sesiones: ya no podrá renovar su token (el actual caduca enseguida)
        sesiones.cerrarTodas(usuario.getId());
        return desactivado;
    }

    @Override
    public Usuario activar(Long id) {
        return usuarioRepositoryPort.guardar(obtener(id).activado());
    }

    // ---------- el equipo, para asignar citas ----------

    @Override
    public List<Usuario> listarActivos() {
        return usuarioRepositoryPort.buscarActivos();
    }

    // ---------- cambiar la propia contraseña (cualquier usuario) ----------

    @Override
    public void cambiarPassword(String email, String passwordActual, String passwordNueva) {
        Usuario usuario = usuarioRepositoryPort.buscarPorEmail(email)
                .orElseThrow(CredencialesInvalidasException::new);
        // hay que demostrar que se sabe la actual (por si alguien usa un token robado)
        if (passwordActual == null || !cifradorPasswordPort.coincide(passwordActual, usuario.getPasswordCifrada())) {
            throw new CredencialesInvalidasException();
        }
        Usuario.validarPassword(passwordNueva); // mínimo 8 caracteres → 400
        usuarioRepositoryPort.guardar(usuario.conPassword(cifradorPasswordPort.cifrar(passwordNueva)));
        // se cierran todas sus sesiones (si alguien tenía su sesión abierta, se queda fuera)
        sesiones.cerrarTodas(usuario.getId());
    }

    // ---------- renovar la sesión sin contraseña (refresh token) ----------

    @Override
    public Sesion renovar(String refreshToken) {
        // el refresh token se GASTA: si alguien lo robó y lo usa después, ya no valdrá
        Long usuarioId = sesiones.consumir(refreshToken).orElseThrow(SesionNoValidaException::new);
        Usuario usuario = usuarioRepositoryPort.buscarPorId(usuarioId).orElseThrow(SesionNoValidaException::new);
        if (!usuario.isActivo()) {
            throw new UsuarioDesactivadoException();
        }
        return sesionPara(usuario);
    }

    @Override
    public void cerrarSesion(String refreshToken) {
        sesiones.cerrar(refreshToken);
    }

    // access token (JWT, dura poco) + refresh token (sesión nueva, dura días)
    private Sesion sesionPara(Usuario usuario) {
        String token = generadorToken.generar(usuario);
        String refreshToken = sesiones.abrir(usuario.getId());
        return new Sesion(token, refreshToken, usuario.getEmail(), usuario.getRol());
    }

    private Usuario obtener(Long id) {
        return usuarioRepositoryPort.buscarPorId(id).orElseThrow(() -> new UsuarioNoEncontradoException(id));
    }

    private boolean esElMismo(Usuario usuario, String email) {
        return usuario.getEmail().equalsIgnoreCase(email);
    }
}
