package com.gestioncomercial.gestion_comercial.usuario.domain.model;

public class Usuario {
    private final Long id;
    private final String email;
    private final String passwordCifrada; // NUNCA la contraseña en texto plano
    private final Rol rol;
    private final boolean activo; // false = desactivado: no puede hacer login

    public Usuario(Long id, String email, String passwordCifrada, Rol rol, boolean activo) {
        this.id = id;
        this.email = email;
        this.passwordCifrada = passwordCifrada;
        this.rol = rol;
        this.activo = activo;
    }

    // un usuario nuevo o leído sin indicar "activo": activo
    public Usuario(Long id, String email, String passwordCifrada, Rol rol) {
        this(id, email, passwordCifrada, rol, true);
    }

    // crear un usuario nuevo: recibe la contraseña YA cifrada
    public static Usuario nuevo(String email, String passwordCifrada, Rol rol) {
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("El email no es válido");
        }
        if (passwordCifrada == null || passwordCifrada.isBlank()) {
            throw new IllegalArgumentException("La contraseña es obligatoria");
        }
        // si no se indica rol, por defecto MONTADOR: el de menos permisos (mínimo privilegio)
        Rol rolFinal = (rol == null) ? Rol.MONTADOR : rol;
        return new Usuario(null, email.trim().toLowerCase(), passwordCifrada, rolFinal);
    }

    // regla de negocio sobre la contraseña ANTES de cifrarla
    public static void validarPassword(String passwordPlana) {
        if (passwordPlana == null || passwordPlana.length() < 8) {
            throw new IllegalArgumentException("La contraseña debe tener al menos 8 caracteres");
        }
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordCifrada() {
        return passwordCifrada;
    }

    public Rol getRol() {
        return rol;
    }

    public boolean isActivo() {
        return activo;
    }

    // ---------- cambios: Usuario es INMUTABLE, cada cambio devuelve un Usuario nuevo ----------

    public Usuario conRol(Rol nuevoRol) {
        if (nuevoRol == null) {
            throw new IllegalArgumentException("El rol es obligatorio");
        }
        return new Usuario(id, email, passwordCifrada, nuevoRol, activo);
    }

    public Usuario desactivado() {
        return new Usuario(id, email, passwordCifrada, rol, false);
    }

    public Usuario activado() {
        return new Usuario(id, email, passwordCifrada, rol, true);
    }

    // recibe la contraseña nueva YA cifrada (igual que nuevo(...))
    public Usuario conPassword(String nuevaPasswordCifrada) {
        return new Usuario(id, email, nuevaPasswordCifrada, rol, activo);
    }
}
