package com.gestioncomercial.gestion_comercial.usuario.infrastructure.web;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.gestioncomercial.gestion_comercial.usuario.domain.model.Rol;
import com.gestioncomercial.gestion_comercial.usuario.infrastructure.persistence.UsuarioEntity;
import com.gestioncomercial.gestion_comercial.usuario.infrastructure.persistence.UsuarioJpaRepository;

// la gestión de usuarios de punta a punta: HTTP → seguridad → servicio → PostgreSQL (migración V3).
// jwt() simula un token con email (subject) y rol: así @AuthenticationPrincipal Jwt sabe quién llama
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UsuarioControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioJpaRepository usuarios;

    private JwtRequestPostProcessor tokenDe(String email, String rol) {
        return jwt().jwt(j -> j.subject(email)).authorities(new SimpleGrantedAuthority("ROLE_" + rol));
    }

    private Long guardar(String email, Rol rol) {
        return usuarios.save(new UsuarioEntity(null, email, "CIFRADA", rol, true)).getId();
    }

    @Test
    @DisplayName("GET /api/usuarios como ADMIN → 200, paginado y SIN contraseñas")
    void listarComoAdmin() throws Exception {
        guardar("listado@cliente.com", Rol.DISENADOR);

        mockMvc.perform(get("/api/usuarios").param("size", "100").with(tokenDe("admin@cliente.com", "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").isNumber())
                .andExpect(jsonPath("$.contenido[0].email").exists())
                .andExpect(jsonPath("$.contenido[0].passwordCifrada").doesNotExist());
    }

    @Test
    @DisplayName("GET /api/usuarios como DISEÑADOR → 403")
    void listarComoComercial() throws Exception {
        mockMvc.perform(get("/api/usuarios").with(tokenDe("ana@cliente.com", "DISENADOR")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /equipo: DISEÑADOR ve email y rol de los activos, sin nada más; MONTADOR → 403")
    void equipo() throws Exception {
        guardar("activa@cliente.com", Rol.MONTADOR);
        Long baja = guardar("ex@cliente.com", Rol.MONTADOR);
        mockMvc.perform(patch("/api/usuarios/" + baja + "/desactivar").with(tokenDe("admin@cliente.com", "ADMIN")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/usuarios/equipo").with(tokenDe("ana@cliente.com", "DISENADOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.email == 'activa@cliente.com')].rol").value("MONTADOR"))
                .andExpect(jsonPath("$[?(@.email == 'ex@cliente.com')]").isEmpty())
                .andExpect(jsonPath("$[0].id").doesNotExist());

        mockMvc.perform(get("/api/usuarios/equipo").with(tokenDe("luis@cliente.com", "MONTADOR")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PATCH /{id}/rol como ADMIN cambia el rol")
    void cambiarRol() throws Exception {
        Long id = guardar("rol@cliente.com", Rol.DISENADOR);

        mockMvc.perform(patch("/api/usuarios/" + id + "/rol").with(tokenDe("admin@cliente.com", "ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content("{ \"rol\": \"ADMIN\" }"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("ADMIN"));
    }

    @Test
    @DisplayName("Un ADMIN que intenta desactivarse a sí mismo → 409")
    void desactivarseASiMismo() throws Exception {
        Long id = guardar("yo-admin@cliente.com", Rol.ADMIN);

        mockMvc.perform(patch("/api/usuarios/" + id + "/desactivar").with(tokenDe("yo-admin@cliente.com", "ADMIN")))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Desactivar y activar un usuario que existe → activo false / true")
    void desactivarYActivar() throws Exception {
        Long id = guardar("baja@cliente.com", Rol.DISENADOR);

        mockMvc.perform(patch("/api/usuarios/" + id + "/desactivar").with(tokenDe("admin@cliente.com", "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));
        mockMvc.perform(patch("/api/usuarios/" + id + "/activar").with(tokenDe("admin@cliente.com", "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(true));
    }

    @Test
    @DisplayName("Desactivar un usuario que no existe → 404")
    void desactivarInexistente() throws Exception {
        mockMvc.perform(patch("/api/usuarios/999999/desactivar").with(tokenDe("admin@cliente.com", "ADMIN")))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Un DISEÑADOR puede usar /yo/password (no es solo de ADMIN): con la actual mal → 401")
    void cambiarMiPasswordComoComercial() throws Exception {
        guardar("comercial@cliente.com", Rol.DISENADOR);

        // la contraseña guardada es "CIFRADA" (no es un BCrypt real): "loquesea" no coincide → 401,
        // lo que demuestra que pasó la seguridad (no es 403) y llegó a la regla de la contraseña actual
        mockMvc.perform(patch("/api/usuarios/yo/password").with(tokenDe("comercial@cliente.com", "DISENADOR"))
                .contentType(MediaType.APPLICATION_JSON).content("{ \"actual\": \"loquesea\", \"nueva\": \"nueva1234\" }"))
                .andExpect(status().isUnauthorized());
    }
}
