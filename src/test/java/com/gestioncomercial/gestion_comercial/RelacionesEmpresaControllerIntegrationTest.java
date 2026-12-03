package com.gestioncomercial.gestion_comercial;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.gestioncomercial.gestion_comercial.contacto.infrastructure.persistence.ContactoEntity;
import com.gestioncomercial.gestion_comercial.contacto.infrastructure.persistence.ContactoJpaRepository;

// tests de los endpoints internos que usa empresa-service.
// SIN @WithMockUser a propósito: tienen que funcionar sin token
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RelacionesEmpresaControllerIntegrationTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private ContactoJpaRepository contactoRepository;

        @Test
        @DisplayName("GET /internal/.../tiene-contactos responde true si la empresa tiene contactos (sin token)")
        void tieneContactos() throws Exception {
                contactoRepository.save(new ContactoEntity(null, "Ana", null, null, null, null, 7L));

                mockMvc.perform(get("/internal/empresas/7/tiene-contactos"))
                                .andExpect(status().isOk())
                                .andExpect(content().string("true"));
        }

        @Test
        @DisplayName("GET /internal/... responde false si la empresa no tiene nada (sin token)")
        void sinNadaRelacionado() throws Exception {
                mockMvc.perform(get("/internal/empresas/999999/tiene-contactos"))
                                .andExpect(content().string("false"));
                mockMvc.perform(get("/internal/empresas/999999/tiene-oportunidades"))
                                .andExpect(content().string("false"));
        }

        @Test
        @DisplayName("GET /internal/.../tiene-actividades ya no existe en el monolito (está en actividad-service)")
        void actividadesYaNoEstanAqui() throws Exception {
                mockMvc.perform(get("/internal/empresas/999999/tiene-actividades"))
                                .andExpect(status().is4xxClientError());
        }
}
