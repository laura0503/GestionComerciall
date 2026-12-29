package com.gestioncomercial.gestion_comercial.espacio.infrastructure.web;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.gestioncomercial.gestion_comercial.espacio.infrastructure.persistence.EspacioJpaRepository;
import com.gestioncomercial.gestion_comercial.proyecto.domain.model.Fase;
import com.gestioncomercial.gestion_comercial.proyecto.infrastructure.persistence.ProyectoEntity;
import com.gestioncomercial.gestion_comercial.proyecto.infrastructure.persistence.ProyectoJpaRepository;
import com.jayway.jsonpath.JsonPath;

// tests de integración de espacios: HTTP → service → BD real (Testcontainers + Flyway)
@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN") // usuario fingido ADMIN: puede borrar
@Transactional
class EspacioControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProyectoJpaRepository proyectoRepository;

    @Autowired
    private EspacioJpaRepository espacioRepository;

    // un proyecto directamente en la BD (cliente_id no tiene FK: vale un id inventado)
    private Long guardarProyecto(String titulo) {
        return proyectoRepository.save(new ProyectoEntity(null, titulo, new BigDecimal("1000"), Fase.IDEA,
                null, 1000L, null)).getId();
    }

    // añade un espacio por la API y devuelve su id
    private Integer crearEspacio(Long proyectoId, String json) throws Exception {
        String respuesta = mockMvc.perform(post("/api/proyectos/{id}/espacios", proyectoId)
                .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(respuesta, "$.id");
    }

    @Test
    @DisplayName("Un piso con varios espacios: se crean y se listan en orden")
    void pisoConVariosEspacios() throws Exception {
        Long piso = guardarProyecto("Piso de Ana");
        crearEspacio(piso, """
                { "tipo": "SALON" }
                """);
        crearEspacio(piso, """
                { "tipo": "DORMITORIO", "nombre": "Dormitorio de los niños",
                  "pared": "#dce9f2", "suelo": "#a87b55", "muebles": "#3f5468", "detalles": "#e9c27a" }
                """);

        mockMvc.perform(get("/api/proyectos/{id}/espacios", piso))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].tipo").value("SALON"))
                .andExpect(jsonPath("$[0].pared").value("#c9cdb4")) // los de por defecto
                .andExpect(jsonPath("$[1].nombre").value("Dormitorio de los niños"))
                .andExpect(jsonPath("$[1].pared").value("#dce9f2"));
    }

    @Test
    @DisplayName("Un proyecto sin espacios devuelve lista vacía; uno que no existe, 404")
    void sinEspaciosOInexistente() throws Exception {
        Long salon = guardarProyecto("Salón de Marta");

        mockMvc.perform(get("/api/proyectos/{id}/espacios", salon))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mockMvc.perform(get("/api/proyectos/{id}/espacios", 999999))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Un color mal escrito responde 400 con el error en ese color")
    void colorMalEscrito() throws Exception {
        Long salon = guardarProyecto("Salón de Marta");

        mockMvc.perform(post("/api/proyectos/{id}/espacios", salon).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "tipo": "SALON", "pared": "#dce9f2", "suelo": "marron", "muebles": "#3f5468", "detalles": "#e9c27a" }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.suelo").value("El color tiene que tener el formato #a1b2c3"));
    }

    @Test
    @DisplayName("Sin tipo responde 400 con el error en tipo")
    void sinTipo() throws Exception {
        Long salon = guardarProyecto("Salón de Marta");

        mockMvc.perform(post("/api/proyectos/{id}/espacios", salon).contentType(MediaType.APPLICATION_JSON)
                .content("{ \"nombre\": \"Salón\" }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.tipo").value("El tipo de espacio es obligatorio"));
    }

    @Test
    @DisplayName("PUT cambia el tipo y el nombre y conserva los colores si no se envían")
    void actualizar() throws Exception {
        Long piso = guardarProyecto("Piso de Ana");
        Integer cocina = crearEspacio(piso, """
                { "tipo": "COCINA", "pared": "#dce9f2", "suelo": "#a87b55", "muebles": "#3f5468", "detalles": "#e9c27a" }
                """);

        mockMvc.perform(put("/api/proyectos/{p}/espacios/{e}", piso, cocina).contentType(MediaType.APPLICATION_JSON)
                .content("{ \"tipo\": \"COMEDOR\", \"nombre\": \"Cocina-comedor\" }"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("COMEDOR"))
                .andExpect(jsonPath("$.nombre").value("Cocina-comedor"))
                .andExpect(jsonPath("$.pared").value("#dce9f2"));
    }

    @Test
    @DisplayName("El espacio de otro proyecto da 404 desde la URL de este")
    void espacioDeOtroProyecto() throws Exception {
        Long ana = guardarProyecto("Piso de Ana");
        Long marta = guardarProyecto("Salón de Marta");
        Integer banoDeAna = crearEspacio(ana, "{ \"tipo\": \"BANO\" }");

        mockMvc.perform(delete("/api/proyectos/{p}/espacios/{e}", marta, banoDeAna))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/proyectos/{id}/espacios", ana))
                .andExpect(jsonPath("$", hasSize(1))); // sigue ahí
    }

    @Test
    @DisplayName("Al borrar el proyecto se borran sus espacios (ON DELETE CASCADE)")
    void borrarProyectoBorraEspacios() throws Exception {
        Long piso = guardarProyecto("Piso de Ana");
        crearEspacio(piso, "{ \"tipo\": \"SALON\" }");
        crearEspacio(piso, "{ \"tipo\": \"BANO\" }");

        mockMvc.perform(delete("/api/proyectos/{id}", piso))
                .andExpect(status().isNoContent());
        proyectoRepository.flush(); // manda el DELETE a la BD ya, dentro de la transacción del test

        assertEquals(0, espacioRepository.findByProyectoIdOrderById(piso).size());
    }
}
