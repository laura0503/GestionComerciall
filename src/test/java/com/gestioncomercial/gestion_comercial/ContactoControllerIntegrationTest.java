package com.gestioncomercial.gestion_comercial;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.gestioncomercial.gestion_comercial.contacto.application.port.out.EmpresaDeContactoPort;

// tests de integración de contactos: comprueban la cadena entera
// controller → caso de uso → service → adaptador JPA → BD (con su @ManyToOne)
@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN") // usuario fingido ADMIN: puede borrar
@Transactional
class ContactoControllerIntegrationTest {

        @Autowired
        private MockMvc mockMvc;

        // sustituye al adaptador HTTP: los tests no llaman a empresa-service (8081) de verdad
        @MockitoBean
        private EmpresaDeContactoPort empresas;

        // ids inventados: las empresas viven en empresa-service, aquí no hay tabla donde guardarlas
        private long siguienteEmpresaId = 1000;

        // "da de alta" una empresa en el 8081 simulado y devuelve su id
        private Long guardarEmpresa(String nombre) {
                Long empresaId = siguienteEmpresaId++;
                // "si te preguntan por esta empresa, responde con su nombre" (como haría el 8081)
                when(empresas.buscarNombre(empresaId)).thenReturn(Optional.of(nombre));
                return empresaId;
        }

        // crea un contacto por la API y devuelve el JSON de la respuesta
        private String crearContacto(String nombre, Long empresaId) throws Exception {
                String json = """
                                { "nombre": "%s", "email": "%s@acme.com", "empresaId": %d }
                                """.formatted(nombre, nombre.toLowerCase(), empresaId);
                return mockMvc.perform(post("/api/contactos").contentType(MediaType.APPLICATION_JSON).content(json))
                                .andExpect(status().isCreated())
                                .andReturn().getResponse().getContentAsString();
        }

        @Test
        @DisplayName("POST /api/contactos crea el contacto y devuelve el nombre de su empresa")
        void crearContacto() throws Exception {
                Long acme = guardarEmpresa("Acme");
                String json = """
                                { "nombre": "Ana", "email": "ana@acme.com", "empresaId": %d }
                                """.formatted(acme);

                mockMvc.perform(post("/api/contactos").contentType(MediaType.APPLICATION_JSON).content(json))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.id").isNumber())
                                .andExpect(jsonPath("$.nombre").value("Ana"))
                                .andExpect(jsonPath("$.empresaId").value(acme))
                                .andExpect(jsonPath("$.empresaNombre").value("Acme"));
        }

        @Test
        @DisplayName("POST /api/contactos con una empresa que no existe responde 404")
        void crearConEmpresaInexistente() throws Exception {
                String json = """
                                { "nombre": "Ana", "empresaId": 999999 }
                                """;

                mockMvc.perform(post("/api/contactos").contentType(MediaType.APPLICATION_JSON).content(json))
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.mensaje").value("Empresa no encontrada con id 999999"));
        }

        @Test
        @DisplayName("GET /api/empresas/{id}/contactos solo devuelve los de esa empresa")
        void listarPorEmpresa() throws Exception {
                Long acme = guardarEmpresa("Acme");
                Long pepe = guardarEmpresa("Bar Pepe");
                crearContacto("Ana", acme);
                crearContacto("Luis", pepe);

                mockMvc.perform(get("/api/empresas/" + acme + "/contactos"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$", hasSize(1)))
                                .andExpect(jsonPath("$[0].nombre").value("Ana"))
                                .andExpect(jsonPath("$[0].empresaNombre").value("Acme"));
        }

        @Test
        @DisplayName("PUT /api/contactos/{id} puede cambiar el contacto de empresa")
        void cambiarDeEmpresa() throws Exception {
                Long acme = guardarEmpresa("Acme");
                Long pepe = guardarEmpresa("Bar Pepe");
                String creado = crearContacto("Ana", acme);
                Integer id = com.jayway.jsonpath.JsonPath.read(creado, "$.id");

                String json = """
                                { "nombre": "Ana", "empresaId": %d }
                                """.formatted(pepe);

                mockMvc.perform(put("/api/contactos/" + id).contentType(MediaType.APPLICATION_JSON).content(json))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.empresaId").value(pepe))
                                .andExpect(jsonPath("$.empresaNombre").value("Bar Pepe"));
        }

        @Test
        @DisplayName("DELETE /api/contactos/{id} lo borra y después responde 404")
        void borrarContacto() throws Exception {
                Long acme = guardarEmpresa("Acme");
                Integer id = com.jayway.jsonpath.JsonPath.read(crearContacto("Ana", acme), "$.id");

                mockMvc.perform(delete("/api/contactos/" + id))
                                .andExpect(status().isNoContent());

                mockMvc.perform(get("/api/contactos/" + id))
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.mensaje").value("Contacto no encontrado con id " + id));
        }

        @Test
        @DisplayName("GET /api/contactos?page=1&size=2 devuelve la segunda página y los totales")
        void listarPaginado() throws Exception {
                Long acme = guardarEmpresa("Acme");
                for (String nombre : new String[] { "Ana", "Bea", "Carla", "Dani", "Eva" }) {
                        crearContacto(nombre, acme);
                }

                // 5 contactos ordenados por nombre, de 2 en 2 → página 1 = Carla y Dani
                mockMvc.perform(get("/api/contactos").param("page", "1").param("size", "2").param("sort", "nombre"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.contenido", hasSize(2)))
                                .andExpect(jsonPath("$.contenido[0].nombre").value("Carla"))
                                .andExpect(jsonPath("$.contenido[1].nombre").value("Dani"))
                                .andExpect(jsonPath("$.contenido[0].empresaNombre").value("Acme"))
                                .andExpect(jsonPath("$.pagina").value(1))
                                .andExpect(jsonPath("$.tamano").value(2))
                                .andExpect(jsonPath("$.totalElementos").value(5))
                                .andExpect(jsonPath("$.totalPaginas").value(3));
        }

        @Test
        @DisplayName("GET /api/contactos con size=500 o sort inventado responde 400")
        void listarPaginacionInvalida() throws Exception {
                mockMvc.perform(get("/api/contactos").param("size", "500"))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.mensaje").value("El tamaño debe estar entre 1 y 100"));

                mockMvc.perform(get("/api/contactos").param("sort", "patata"))
                                .andExpect(status().isBadRequest());

                mockMvc.perform(get("/api/contactos").param("page", "-1"))
                                .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("POST /api/contactos con varios datos mal (@Valid) → 400 con TODOS los errores a la vez")
        void crearConDatosNoValidos() throws Exception {
                mockMvc.perform(post("/api/contactos").contentType(MediaType.APPLICATION_JSON).content("""
                                { "nombre": "", "email": "esto-no-es-un-email" }
                                """))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.mensaje").value("Hay datos no válidos"))
                                .andExpect(jsonPath("$.errores.nombre").value("El nombre del contacto es obligatorio"))
                                .andExpect(jsonPath("$.errores.email").value("El email del contacto no es válido"))
                                .andExpect(jsonPath("$.errores.empresaId").value("La empresa del contacto es obligatoria"));
        }
}
