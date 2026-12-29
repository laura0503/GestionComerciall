package com.gestioncomercial.cita.infrastructure.web;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.gestioncomercial.cita.application.port.out.ClienteConsultaPort;
import com.jayway.jsonpath.JsonPath;

// tests de integración de cita-service: la cadena entera con una BD H2 en memoria
// (vinieron del monolito; solo ha cambiado el paquete)
@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN") // usuario fingido ADMIN: puede borrar
@Transactional
class CitaControllerIntegrationTest {

        @Autowired
        private MockMvc mockMvc;

        // sustituye al adaptador HTTP: los tests no llaman a cliente-service (8081) de verdad.
        // Si no se le dice nada, un mock devuelve false → "no existe" (lo usa el test de la 999999)
        @MockitoBean
        private ClienteConsultaPort clienteConsulta;

        // ids inventados: los clientes viven en cliente-service, aquí no hay tabla donde guardarlas
        private long siguienteClienteId = 1000;

        // "da de alta" un cliente en el 8081 simulado y devuelve su id
        private Long guardarCliente(String nombre) {
                Long clienteId = siguienteClienteId++;
                // "si te preguntan si existe este cliente, di que sí" (como haría el 8081)
                when(clienteConsulta.existeCliente(clienteId)).thenReturn(true);
                return clienteId;
        }

        // registra una cita por la API con la fecha indicada y devuelve su id
        private Integer crearCita(Long clienteId, String fecha) throws Exception {
                String json = """
                                { "tipo": "LLAMADA", "asunto": "Llamar a Ana", "fecha": "%s", "clienteId": %d }
                                """.formatted(fecha, clienteId);
                String respuesta = mockMvc.perform(post("/api/citas")
                                .contentType(MediaType.APPLICATION_JSON).content(json))
                                .andExpect(status().isCreated())
                                .andReturn().getResponse().getContentAsString();
                return JsonPath.read(respuesta, "$.id");
        }

        @Test
        @DisplayName("POST registra la cita pendiente y aparece en las de su cliente")
        void registrarYListarPorCliente() throws Exception {
                Long acme = guardarCliente("Acme");
                String json = """
                                { "tipo": "REUNION", "asunto": "Demo del producto", "fecha": "2030-01-15T10:00:00", "clienteId": %d }
                                """
                                .formatted(acme);

                mockMvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON).content(json))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.tipo").value("REUNION"))
                                .andExpect(jsonPath("$.completada").value(false));

                mockMvc.perform(get("/api/clientes/" + acme + "/citas"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$", hasSize(1)))
                                .andExpect(jsonPath("$[0].asunto").value("Demo del producto"));
        }

        @Test
        @DisplayName("POST en un cliente que no existe responde 400")
        void registrarEnClienteInexistente() throws Exception {
                mockMvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                { "tipo": "LLAMADA", "asunto": "Llamar", "fecha": "2030-01-15T10:00:00", "clienteId": 999999 }
                                                """))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.mensaje").value("El cliente 999999 no existe"));
        }

        @Test
        @DisplayName("PATCH /completar la completa, y completarla otra vez responde 409")
        void completarDosVeces() throws Exception {
                Long acme = guardarCliente("Acme");
                Integer id = crearCita(acme, "2030-01-15T10:00:00");

                mockMvc.perform(patch("/api/citas/" + id + "/completar"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.completada").value(true));

                mockMvc.perform(patch("/api/citas/" + id + "/completar"))
                                .andExpect(status().isConflict())
                                .andExpect(jsonPath("$.mensaje").value("La cita " + id + " ya está completada"));
        }

        @Test
        @DisplayName("GET /vencidas devuelve solo las pendientes con fecha pasada")
        void listarVencidas() throws Exception {
                Long acme = guardarCliente("Acme");
                Integer vencida = crearCita(acme, "2020-01-15T10:00:00");
                crearCita(acme, "2030-01-15T10:00:00"); // futura: no está vencida

                mockMvc.perform(get("/api/citas/vencidas"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$", hasSize(1)))
                                .andExpect(jsonPath("$[0].id").value(vencida));
        }

        @Test
        @DisplayName("GET /internal/.../tiene-citas responde true si el cliente tiene citas")
        void clienteConCitas() throws Exception {
                // cliente-service hace esta pregunta antes de borrar un cliente (→ 409 si es true)
                Long acme = guardarCliente("Acme");
                crearCita(acme, "2030-01-15T10:00:00");

                mockMvc.perform(get("/internal/clientes/" + acme + "/tiene-citas"))
                                .andExpect(status().isOk())
                                .andExpect(content().string("true"));
        }

        @Test
        @WithAnonymousUser // SIN token: cliente-service pregunta sin token
        @DisplayName("GET /internal/.../tiene-citas funciona sin token y responde false si no hay nada")
        void internoSinToken() throws Exception {
                mockMvc.perform(get("/internal/clientes/999999/tiene-citas"))
                                .andExpect(status().isOk())
                                .andExpect(content().string("false"));
        }

        @Test
        @WithAnonymousUser
        @DisplayName("GET /api/citas/vencidas sin token responde 401")
        void apiSinToken() throws Exception {
                mockMvc.perform(get("/api/citas/vencidas"))
                                .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("DELETE borra la cita y después responde 404")
        void borrarCita() throws Exception {
                Long acme = guardarCliente("Acme");
                Integer id = crearCita(acme, "2030-01-15T10:00:00");

                mockMvc.perform(delete("/api/citas/" + id))
                                .andExpect(status().isNoContent());

                mockMvc.perform(get("/api/citas/" + id))
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.mensaje").value("Cita no encontrada con id " + id));
        }

        @Test
        @DisplayName("POST sin tipo, asunto, fecha ni cliente (@Valid) → 400 con los 4 errores")
        void registrarConDatosNoValidos() throws Exception {
                mockMvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON).content("""
                                { "asunto": "   " }
                                """))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.errores.tipo").value("El tipo de la cita es obligatorio"))
                                .andExpect(jsonPath("$.errores.asunto").value("El asunto de la cita es obligatorio"))
                                .andExpect(jsonPath("$.errores.fecha").value("La fecha de la cita es obligatoria"))
                                .andExpect(jsonPath("$.errores.clienteId").value("El cliente de la cita es obligatorio"));
        }

        @Test
        @DisplayName("PUT cambia los datos y una cita completada lo sigue estando")
        void modificarCita() throws Exception {
                Long acme = guardarCliente("Acme");
                Integer id = crearCita(acme, "2030-01-15T10:00:00");
                mockMvc.perform(patch("/api/citas/" + id + "/completar")).andExpect(status().isOk());

                mockMvc.perform(put("/api/citas/" + id).contentType(MediaType.APPLICATION_JSON).content("""
                                { "tipo": "VISITA", "asunto": "Medir el salón", "fecha": "2030-01-16T12:30:00", "clienteId": %d }
                                """.formatted(acme)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.id").value(id))
                                .andExpect(jsonPath("$.tipo").value("VISITA"))
                                .andExpect(jsonPath("$.asunto").value("Medir el salón"))
                                .andExpect(jsonPath("$.fecha").value("2030-01-16T12:30:00"))
                                .andExpect(jsonPath("$.completada").value(true));
        }

        @Test
        @DisplayName("El responsable se guarda en minúsculas, se puede quitar y tiene que ser un email")
        void responsable() throws Exception {
                Long acme = guardarCliente("Acme");
                String json = """
                                { "tipo": "VISITA", "asunto": "Medir", "fecha": "2030-01-16T12:30:00", "clienteId": %d, "responsable": %s }
                                """;

                String creada = mockMvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON)
                                .content(json.formatted(acme, "\"Laura@email.com\"")))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.responsable").value("laura@email.com"))
                                .andReturn().getResponse().getContentAsString();
                Integer id = JsonPath.read(creada, "$.id");

                mockMvc.perform(put("/api/citas/" + id).contentType(MediaType.APPLICATION_JSON)
                                .content(json.formatted(acme, "null")))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.responsable").isEmpty());

                mockMvc.perform(put("/api/citas/" + id).contentType(MediaType.APPLICATION_JSON)
                                .content(json.formatted(acme, "\"laura\"")))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.errores.responsable").value("El email de quien va no es válido"));
        }

        @Test
        @DisplayName("PUT de una cita que no existe responde 404")
        void modificarInexistente() throws Exception {
                mockMvc.perform(put("/api/citas/999999").contentType(MediaType.APPLICATION_JSON).content("""
                                { "tipo": "VISITA", "asunto": "Medir", "fecha": "2030-01-16T12:30:00", "clienteId": 1 }
                                """))
                                .andExpect(status().isNotFound());
        }

        @Test
        @WithMockUser(roles = "MONTADOR")
        @DisplayName("Un MONTADOR solo mira: consultar 200, crear 403")
        void montadorSoloMira() throws Exception {
            mockMvc.perform(get("/api/citas/vencidas")).andExpect(status().isOk());
            mockMvc.perform(post("/api/citas").contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isForbidden());
        }

                @Test
        @DisplayName("GET /citas?desde&hasta devuelve las de esos días, ordenadas y con el último día entero")
        void agendaEntreFechas() throws Exception {
                Long acme = guardarCliente("Acme");
                Integer domingo = crearCita(acme, "2031-01-12T18:00:00");
                Integer lunes = crearCita(acme, "2031-01-06T10:00:00");
                crearCita(acme, "2031-01-13T00:00:00"); // lunes siguiente: fuera

                mockMvc.perform(get("/api/citas").param("desde", "2031-01-06").param("hasta", "2031-01-12"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$", hasSize(2)))
                                .andExpect(jsonPath("$[0].id").value(lunes))
                                .andExpect(jsonPath("$[1].id").value(domingo));
        }
}
