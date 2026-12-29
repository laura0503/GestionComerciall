package com.gestioncomercial.gestion_comercial.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.gestioncomercial.gestion_comercial.usuario.application.port.in.RegistrarUsuarioUseCase;
import com.gestioncomercial.gestion_comercial.usuario.domain.model.Rol;
import com.jayway.jsonpath.JsonPath;

// comprueba el "portero": SIN @WithMockUser, con tokens de verdad
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SeguridadIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RegistrarUsuarioUseCase registrarUseCase;

    // crea un usuario con ese rol (sin pasar por la API) y hace login de verdad
    // para conseguir su token
    private String obtenerToken(Rol rol) throws Exception {
        String email = rol.name().toLowerCase() + "@email.com"; // admin@email.com o comercial@email.com
        registrarUseCase.registrar(email, "password123", rol);

        String respuesta = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "email": "%s", "password": "password123" }
                        """.formatted(email)))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(respuesta, "$.token");
    }

    @Test
    @DisplayName("Sin token, la API responde 401")
    void sinToken() throws Exception {
        mockMvc.perform(get("/api/contactos"))
                .andExpect(status().isUnauthorized())
                // el portero responde con nuestro formato de error, no con el body vacío
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.mensaje").value("Falta el token o no es válido"));
    }

    @Test
    @DisplayName("Con un token inventado, la API responde 401")
    void tokenFalso() throws Exception {
        mockMvc.perform(get("/api/contactos").header("Authorization", "Bearer esto.no.esunjwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Con el token del login, la API responde 200")
    void tokenValido() throws Exception {
        String token = obtenerToken(Rol.DISENADOR);

        mockMvc.perform(get("/api/contactos").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Swagger sigue abierto sin token")
    void swaggerAbierto() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("El estado de la app (/actuator/health) está abierto sin token")
    void healthAbierto() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    @DisplayName("Las probes de Kubernetes (/actuator/health/liveness y /readiness) están abiertas sin token")
    void probesAbiertas() throws Exception {
        mockMvc.perform(get("/actuator/health/liveness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        mockMvc.perform(get("/actuator/health/readiness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    @DisplayName("Un DISEÑADOR no puede borrar un proyecto: 403")
    void disenadorNoPuedeBorrarProyecto() throws Exception {
        String token = obtenerToken(Rol.DISENADOR);

        mockMvc.perform(delete("/api/proyectos/999").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.mensaje").value("No tienes permiso para realizar esta operación"));
    }

    @Test
    @DisplayName("Un ADMIN sí puede borrar: pasa el portero (404 porque el contacto 999 no existe)")
    void adminPuedeBorrar() throws Exception {
        String token = obtenerToken(Rol.ADMIN);

        mockMvc.perform(delete("/api/contactos/999").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Un DISEÑADOR sí puede borrar contactos y espacios: pasa el portero (404, no 403)")
    void disenadorBorraContactosYEspacios() throws Exception {
        String token = obtenerToken(Rol.DISENADOR);

        mockMvc.perform(delete("/api/contactos/999999").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/proyectos/999999/espacios/1").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Un MONTADOR solo mira: consultar 200; crear, modificar y borrar 403")
    void montadorSoloMira() throws Exception {
        String token = "Bearer " + obtenerToken(Rol.MONTADOR);

        mockMvc.perform(get("/api/proyectos").header("Authorization", token)).andExpect(status().isOk());

        mockMvc.perform(post("/api/proyectos").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/proyectos/1/fase").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/contactos/1").header("Authorization", token)).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Un MONTADOR sí puede cambiar SU contraseña: con la actual mal, 401 y no 403")
    void montadorCambiaSuPassword() throws Exception {
        String token = obtenerToken(Rol.MONTADOR);

        mockMvc.perform(patch("/api/usuarios/yo/password").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{ \"actual\": \"loquesea\", \"nueva\": \"nueva1234\" }"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Un DISEÑADOR no puede crear usuarios: 403")
    void disenadorNoPuedeRegistrar() throws Exception {
        String token = obtenerToken(Rol.DISENADOR);

        mockMvc.perform(post("/api/auth/registro").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "email": "nuevo@email.com", "password": "password123" }
                        """))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Si un DISEÑADOR se cambia el rol a ADMIN en el token, la firma no cuadra: 401")
    void rolFalsificado() throws Exception {
        String token = obtenerToken(Rol.DISENADOR);

        // separa cabecera.payload.firma
        String[] partes = token.split("\\.");
        String payload = new String(Base64.getUrlDecoder().decode(partes[1]), StandardCharsets.UTF_8);

        // se pone ADMIN y monta el token con la firma original
        String payloadFalso = payload.replace("DISENADOR", "ADMIN");
        String tokenFalso = partes[0] + "."
                + Base64.getUrlEncoder().withoutPadding().encodeToString(payloadFalso.getBytes(StandardCharsets.UTF_8))
                + "." + partes[2];

        mockMvc.perform(delete("/api/contactos/999").header("Authorization", "Bearer " + tokenFalso))
                .andExpect(status().isUnauthorized());
    }

}
