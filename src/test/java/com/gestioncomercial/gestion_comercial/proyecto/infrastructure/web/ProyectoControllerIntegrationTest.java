package com.gestioncomercial.gestion_comercial.proyecto.infrastructure.web;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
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

import com.gestioncomercial.gestion_comercial.contacto.infrastructure.persistence.ContactoEntity;
import com.gestioncomercial.gestion_comercial.contacto.infrastructure.persistence.ContactoJpaRepository;
import com.gestioncomercial.gestion_comercial.espacio.domain.model.TipoEspacio;
import com.gestioncomercial.gestion_comercial.espacio.infrastructure.persistence.EspacioEntity;
import com.gestioncomercial.gestion_comercial.espacio.infrastructure.persistence.EspacioJpaRepository;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.out.ClienteDeProyectoPort;
import com.jayway.jsonpath.JsonPath;

// tests de integración de proyectos: la cadena entera con la BD de test
@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN") // usuario fingido ADMIN: puede borrar
@Transactional
class ProyectoControllerIntegrationTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private ContactoJpaRepository contactoRepository;

        @Autowired
        private EspacioJpaRepository espacioRepository;

        // sustituye al adaptador HTTP: los tests no llaman a cliente-service (8081) de verdad
        @MockitoBean
        private ClienteDeProyectoPort clientes;

        // ids inventados: los clientes viven en cliente-service, aquí no hay tabla donde guardarlas
        private long siguienteClienteId = 1000;

        // "da de alta" un cliente en el 8081 simulado y devuelve su id
        private Long guardarCliente(String nombre) {
                Long clienteId = siguienteClienteId++;
                // "si te preguntan por este cliente, responde con su nombre" (como haría el 8081)
                when(clientes.buscarNombre(clienteId)).thenReturn(Optional.of(nombre));
                return clienteId;
        }

        private ContactoEntity guardarContacto(String nombre, Long clienteId) {
                return contactoRepository.save(new ContactoEntity(null, nombre, null, null, null, null, clienteId));
        }

        // crea un proyecto por la API y devuelve su id
        private Integer crearProyecto(String titulo, Long clienteId, Long contactoId) throws Exception {
                String json = """
                                { "titulo": "%s", "presupuesto": 1000, "clienteId": %d, "contactoId": %s }
                                """.formatted(titulo, clienteId, contactoId);
                String respuesta = mockMvc.perform(post("/api/proyectos")
                                .contentType(MediaType.APPLICATION_JSON).content(json))
                                .andExpect(status().isCreated())
                                .andReturn().getResponse().getContentAsString();
                return JsonPath.read(respuesta, "$.id");
        }

        @Test
        @DisplayName("POST crea el proyecto en IDEA con los nombres de cliente y contacto")
        void crearProyecto() throws Exception {
                Long acme = guardarCliente("Acme");
                ContactoEntity ana = guardarContacto("Ana", acme);
                String json = """
                                { "titulo": "50 licencias", "presupuesto": 12000.50, "clienteId": %d, "contactoId": %d }
                                """.formatted(acme, ana.getId());

                mockMvc.perform(post("/api/proyectos").contentType(MediaType.APPLICATION_JSON).content(json))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.fase").value("IDEA"))
                                .andExpect(jsonPath("$.clienteNombre").value("Acme"))
                                .andExpect(jsonPath("$.contactoId").value(ana.getId()))
                                .andExpect(jsonPath("$.contactoNombre").value("Ana"));
        }

        @Test
        @DisplayName("Cada proyecto trae su PRIMER espacio (o null si no tiene), para dibujar el pósit")
        void proyectoConSuPrimerEspacio() throws Exception {
                Long acme = guardarCliente("Acme");
                Integer piso = crearProyecto("Piso de Ana", acme, null);
                Integer vacio = crearProyecto("Sin espacios", acme, null);
                espacioRepository.save(new EspacioEntity(null, piso.longValue(), TipoEspacio.BANO, null,
                                "#dce9f2", "#a87b55", "#3f5468", "#e9c27a"));
                espacioRepository.save(new EspacioEntity(null, piso.longValue(), TipoEspacio.SALON, null,
                                "#c9cdb4", "#b98d62", "#5f6b45", "#d99a6c"));

                mockMvc.perform(get("/api/proyectos/{id}", piso))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.espacio.tipo").value("BANO")) // el primero que se añadió
                                .andExpect(jsonPath("$.espacio.pared").value("#dce9f2"));
                mockMvc.perform(get("/api/proyectos/{id}", vacio))
                                .andExpect(jsonPath("$.espacio").doesNotExist());
                // en el listado también, con una sola consulta para todos
                mockMvc.perform(get("/api/clientes/{id}/proyectos", acme))
                                .andExpect(jsonPath("$[?(@.titulo == 'Piso de Ana')].espacio.tipo").value("BANO"));
        }

        @Test
        @DisplayName("POST con fecha de entrega pasada responde 400 con el error en fechaEntrega")
        void crearConFechaPasada() throws Exception {
                Long acme = guardarCliente("Acme");
                String json = """
                                { "titulo": "Salón", "presupuesto": 6000, "clienteId": %d, "fechaEntrega": "%s" }
                                """.formatted(acme, LocalDate.now().minusDays(1));

                mockMvc.perform(post("/api/proyectos").contentType(MediaType.APPLICATION_JSON).content(json))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.errores.fechaEntrega")
                                                .value("La fecha de entrega no puede ser anterior a hoy"));
        }

        @Test
        @DisplayName("POST con un contacto de otro cliente responde 400")
        void crearConContactoDeOtroCliente() throws Exception {
                Long acme = guardarCliente("Acme");
                Long pepe = guardarCliente("Bar Pepe");
                ContactoEntity luis = guardarContacto("Luis", pepe);
                String json = """
                                { "titulo": "50 licencias", "presupuesto": 100, "clienteId": %d, "contactoId": %d }
                                """.formatted(acme, luis.getId());

                mockMvc.perform(post("/api/proyectos").contentType(MediaType.APPLICATION_JSON).content(json))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.mensaje")
                                                .value("El contacto " + luis.getId() + " no pertenece al cliente "
                                                                + acme));
        }

        @Test
        @DisplayName("PATCH /fase mueve el proyecto y GET ?fase= lo encuentra")
        void cambiarFaseYFiltrar() throws Exception {
                Long acme = guardarCliente("Acme");
                Integer id = crearProyecto("50 licencias", acme, null);
                crearProyecto("Otra", acme, null); // se queda en IDEA

                mockMvc.perform(patch("/api/proyectos/" + id + "/fase")
                                .contentType(MediaType.APPLICATION_JSON).content("""
                                                { "fase": "OBRA" }
                                                """))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.fase").value("OBRA"))
                                .andExpect(jsonPath("$.titulo").value("50 licencias"));

                mockMvc.perform(get("/api/proyectos").param("fase", "OBRA"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.contenido", hasSize(1)))
                                .andExpect(jsonPath("$.contenido[0].id").value(id))
                                .andExpect(jsonPath("$.totalElementos").value(1));
        }

        @Test
        @DisplayName("DELETE de un contacto que está en un proyecto responde 409")
        void borrarContactoConProyecto() throws Exception {
                Long acme = guardarCliente("Acme");
                ContactoEntity ana = guardarContacto("Ana", acme);
                crearProyecto("50 licencias", acme, ana.getId());

                mockMvc.perform(delete("/api/contactos/" + ana.getId()))
                                .andExpect(status().isConflict())
                                .andExpect(jsonPath("$.mensaje")
                                                .value("No se puede borrar el contacto " + ana.getId()
                                                                + " porque tiene proyectos"));
        }

        @Test
        @DisplayName("POST con una fase que no existe responde 400 con nuestro formato de error")
        void crearConFaseInexistente() throws Exception {
                Long acme = guardarCliente("Acme");
                String json = """
                                { "titulo": "50 licencias", "presupuesto": 100, "fase": "INVENTADA", "clienteId": %d }
                                """.formatted(acme);

                mockMvc.perform(post("/api/proyectos").contentType(MediaType.APPLICATION_JSON).content(json))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.status").value(400))
                                .andExpect(jsonPath("$.mensaje").value(
                                                "El cuerpo de la petición no es válido: revisa el formato del JSON y los valores enviados"));
        }

        @Test
        @DisplayName("GET ?fase= con una fase que no existe responde 400 indicando el parámetro")
        void filtrarConFaseInexistente() throws Exception {
                mockMvc.perform(get("/api/proyectos").param("fase", "INVENTADA"))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.mensaje")
                                                .value("El parámetro 'fase' tiene un valor no válido: 'INVENTADA'"));
        }

        @Test
        @DisplayName("DELETE borral proyecto y después responde 404")
        void borrarProyecto() throws Exception {
                Long acme = guardarCliente("Acme");
                Integer id = crearProyecto("50 licencias", acme, null);

                mockMvc.perform(delete("/api/proyectos/" + id))
                                .andExpect(status().isNoContent());

                mockMvc.perform(get("/api/proyectos/" + id))
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.mensaje").value("Proyecto no encontrado con id " + id));
        }
}
