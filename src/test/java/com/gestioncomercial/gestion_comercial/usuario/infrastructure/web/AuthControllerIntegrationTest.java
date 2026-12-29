package com.gestioncomercial.gestion_comercial.usuario.infrastructure.web;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.gestioncomercial.gestion_comercial.usuario.application.port.in.GestionarUsuariosUseCase;
import com.gestioncomercial.gestion_comercial.usuario.application.port.in.RegistrarUsuarioUseCase;
import com.gestioncomercial.gestion_comercial.usuario.domain.model.Rol;
import com.gestioncomercial.gestion_comercial.usuario.domain.model.Usuario;

// tests de integración de registro y login: la cadena entera con la BD de test
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser(roles = "ADMIN") // ← NUEVO: registrar usuarios ahora es cosa de un ADMIN
class AuthControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
        @Autowired
    private RegistrarUsuarioUseCase registrarUseCase;

    @Autowired
    private GestionarUsuariosUseCase gestionarUsuarios;

    private void registrar(String email, String password) throws Exception {
        mockMvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content("""
                { "email": "%s", "password": "%s" }
                """.formatted(email, password)))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("POST /registro crea el usuario como MONTADOR (el de menos permisos) y NO devuelve la contraseña")
    void registrarUsuario() throws Exception {
        mockMvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content("""
                { "email": "Ana@Email.com", "password": "password123" }
                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("ana@email.com"))
                .andExpect(jsonPath("$.rol").value("MONTADOR"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordCifrada").doesNotExist());
    }

    @Test
    @DisplayName("POST /registro con un email repetido responde 409")
    void registrarEmailRepetido() throws Exception {
        registrar("ana@email.com", "password123");

        mockMvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content("""
                { "email": "ana@email.com", "password": "otraPassword1" }
                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya existe un usuario con el email ana@email.com"));
    }

    @Test
    @DisplayName("POST /login correcto devuelve un token JWT")
    void loginCorrecto() throws Exception {
        registrar("ana@email.com", "password123");

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                { "email": "ana@email.com", "password": "password123" }
                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value(startsWith("eyJ"))) // todos los JWT empiezan así
                .andExpect(jsonPath("$.email").value("ana@email.com"))
                .andExpect(jsonPath("$.rol").value("MONTADOR"));
    }

    @Test
    @DisplayName("POST /login con la contraseña incorrecta responde 401")
    void loginPasswordIncorrecta() throws Exception {
        registrar("ana@email.com", "password123");

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                { "email": "ana@email.com", "password": "otraPassword" }
                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Email o contraseña incorrectos"));
    }

    // hace login y devuelve el JSON de la respuesta (token + refreshToken)
    private String login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                { "email": "%s", "password": "%s" }
                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private org.springframework.test.web.servlet.ResultActions refrescar(String refreshToken) throws Exception {
        return mockMvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                .content("{ \"refreshToken\": \"%s\" }".formatted(refreshToken)));
    }

    @Test
    @DisplayName("Login devuelve también un refreshToken, y con él se renueva SIN contraseña")
    void renovarConRefresh() throws Exception {
        registrar("ana@email.com", "password123");
        String refresh = com.jayway.jsonpath.JsonPath.read(login("ana@email.com", "password123"), "$.refreshToken");

        refrescar(refresh)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value(startsWith("eyJ")))
                .andExpect(jsonPath("$.refreshToken").isString())
                .andExpect(jsonPath("$.email").value("ana@email.com"));
    }

    @Test
    @DisplayName("Un refreshToken solo vale UNA vez: usarlo de nuevo → 401")
    void refreshDeUnSoloUso() throws Exception {
        registrar("ana@email.com", "password123");
        String refresh = com.jayway.jsonpath.JsonPath.read(login("ana@email.com", "password123"), "$.refreshToken");

        refrescar(refresh).andExpect(status().isOk());
        refrescar(refresh)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("La sesión ha caducado o no es válida. Vuelve a hacer login"));
    }

    @Test
    @DisplayName("Tras el logout, el refreshToken ya no sirve → 401")
    void logout() throws Exception {
        registrar("ana@email.com", "password123");
        String refresh = com.jayway.jsonpath.JsonPath.read(login("ana@email.com", "password123"), "$.refreshToken");

        mockMvc.perform(post("/api/auth/logout").contentType(MediaType.APPLICATION_JSON)
                .content("{ \"refreshToken\": \"%s\" }".formatted(refresh)))
                .andExpect(status().isNoContent());
        refrescar(refresh).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Un refreshToken inventado → 401")
    void refreshInventado() throws Exception {
        refrescar("esto-no-es-un-refresh-token").andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("POST /registro con email mal y contraseña corta (@Valid) → 400 con los 2 errores")
    void registrarConDatosNoValidos() throws Exception {
        mockMvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content("""
                { "email": "sin-arroba", "password": "123" }
                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.email").value("El email no es válido"))
                .andExpect(jsonPath("$.errores.password").value("La contraseña debe tener al menos 8 caracteres"));
    }


 @Test
    @DisplayName("Al renovar, el rol se lee de la BD: si un ADMIN la asciende, el token nuevo ya dice ADMIN")
    void renovarRecogeElRolNuevo() throws Exception {
        Usuario ana = registrarUseCase.registrar("ana@email.com", "password123", Rol.DISENADOR);
        String refresh = com.jayway.jsonpath.JsonPath.read(login("ana@email.com", "password123"), "$.refreshToken");

        // otro admin la asciende mientras ella tiene la sesión abierta
        gestionarUsuarios.cambiarRol(ana.getId(), Rol.ADMIN, "jefe@email.com");

        refrescar(refresh)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("ADMIN"));
    }
}
