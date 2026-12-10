package com.gestioncomercial.actividad;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

import com.gestioncomercial.actividad.application.port.out.EmpresaConsultaPort;
import com.jayway.jsonpath.JsonPath;

// tests de integración de actividad-service: la cadena entera con una BD H2 en memoria
// (vinieron del monolito; solo ha cambiado el paquete)
@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN") // usuario fingido ADMIN: puede borrar
@Transactional
class ActividadControllerIntegrationTest {

        @Autowired
        private MockMvc mockMvc;

        // sustituye al adaptador HTTP: los tests no llaman a empresa-service (8081) de verdad.
        // Si no se le dice nada, un mock devuelve false → "no existe" (lo usa el test de la 999999)
        @MockitoBean
        private EmpresaConsultaPort empresaConsulta;

        // ids inventados: las empresas viven en empresa-service, aquí no hay tabla donde guardarlas
        private long siguienteEmpresaId = 1000;

        // "da de alta" una empresa en el 8081 simulado y devuelve su id
        private Long guardarEmpresa(String nombre) {
                Long empresaId = siguienteEmpresaId++;
                // "si te preguntan si existe esta empresa, di que sí" (como haría el 8081)
                when(empresaConsulta.existeEmpresa(empresaId)).thenReturn(true);
                return empresaId;
        }

        // registra una actividad por la API con la fecha indicada y devuelve su id
        private Integer crearActividad(Long empresaId, String fecha) throws Exception {
                String json = """
                                { "tipo": "LLAMADA", "asunto": "Llamar a Ana", "fecha": "%s", "empresaId": %d }
                                """.formatted(fecha, empresaId);
                String respuesta = mockMvc.perform(post("/api/actividades")
                                .contentType(MediaType.APPLICATION_JSON).content(json))
                                .andExpect(status().isCreated())
                                .andReturn().getResponse().getContentAsString();
                return JsonPath.read(respuesta, "$.id");
        }

        @Test
        @DisplayName("POST registra la actividad pendiente y aparece en las de su empresa")
        void registrarYListarPorEmpresa() throws Exception {
                Long acme = guardarEmpresa("Acme");
                String json = """
                                { "tipo": "REUNION", "asunto": "Demo del producto", "fecha": "2030-01-15T10:00:00", "empresaId": %d }
                                """
                                .formatted(acme);

                mockMvc.perform(post("/api/actividades").contentType(MediaType.APPLICATION_JSON).content(json))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.tipo").value("REUNION"))
                                .andExpect(jsonPath("$.completada").value(false));

                mockMvc.perform(get("/api/empresas/" + acme + "/actividades"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$", hasSize(1)))
                                .andExpect(jsonPath("$[0].asunto").value("Demo del producto"));
        }

        @Test
        @DisplayName("POST en una empresa que no existe responde 400")
        void registrarEnEmpresaInexistente() throws Exception {
                mockMvc.perform(post("/api/actividades").contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                { "tipo": "LLAMADA", "asunto": "Llamar", "fecha": "2030-01-15T10:00:00", "empresaId": 999999 }
                                                """))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.mensaje").value("La empresa 999999 no existe"));
        }

        @Test
        @DisplayName("PATCH /completar la completa, y completarla otra vez responde 409")
        void completarDosVeces() throws Exception {
                Long acme = guardarEmpresa("Acme");
                Integer id = crearActividad(acme, "2030-01-15T10:00:00");

                mockMvc.perform(patch("/api/actividades/" + id + "/completar"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.completada").value(true));

                mockMvc.perform(patch("/api/actividades/" + id + "/completar"))
                                .andExpect(status().isConflict())
                                .andExpect(jsonPath("$.mensaje").value("La actividad " + id + " ya está completada"));
        }

        @Test
        @DisplayName("GET /vencidas devuelve solo las pendientes con fecha pasada")
        void listarVencidas() throws Exception {
                Long acme = guardarEmpresa("Acme");
                Integer vencida = crearActividad(acme, "2020-01-15T10:00:00");
                crearActividad(acme, "2030-01-15T10:00:00"); // futura: no está vencida

                mockMvc.perform(get("/api/actividades/vencidas"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$", hasSize(1)))
                                .andExpect(jsonPath("$[0].id").value(vencida));
        }

        @Test
        @DisplayName("GET /internal/.../tiene-actividades responde true si la empresa tiene actividades")
        void empresaConActividades() throws Exception {
                // empresa-service hace esta pregunta antes de borrar una empresa (→ 409 si es true)
                Long acme = guardarEmpresa("Acme");
                crearActividad(acme, "2030-01-15T10:00:00");

                mockMvc.perform(get("/internal/empresas/" + acme + "/tiene-actividades"))
                                .andExpect(status().isOk())
                                .andExpect(content().string("true"));
        }

        @Test
        @WithAnonymousUser // SIN token: empresa-service pregunta sin token
        @DisplayName("GET /internal/.../tiene-actividades funciona sin token y responde false si no hay nada")
        void internoSinToken() throws Exception {
                mockMvc.perform(get("/internal/empresas/999999/tiene-actividades"))
                                .andExpect(status().isOk())
                                .andExpect(content().string("false"));
        }

        @Test
        @WithAnonymousUser
        @DisplayName("GET /api/actividades/vencidas sin token responde 401")
        void apiSinToken() throws Exception {
                mockMvc.perform(get("/api/actividades/vencidas"))
                                .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("DELETE borra la actividad y después responde 404")
        void borrarActividad() throws Exception {
                Long acme = guardarEmpresa("Acme");
                Integer id = crearActividad(acme, "2030-01-15T10:00:00");

                mockMvc.perform(delete("/api/actividades/" + id))
                                .andExpect(status().isNoContent());

                mockMvc.perform(get("/api/actividades/" + id))
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.mensaje").value("Actividad no encontrada con id " + id));
        }

        @Test
        @DisplayName("POST sin tipo, asunto, fecha ni empresa (@Valid) → 400 con los 4 errores")
        void registrarConDatosNoValidos() throws Exception {
                mockMvc.perform(post("/api/actividades").contentType(MediaType.APPLICATION_JSON).content("""
                                { "asunto": "   " }
                                """))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.errores.tipo").value("El tipo de la actividad es obligatorio"))
                                .andExpect(jsonPath("$.errores.asunto").value("El asunto de la actividad es obligatorio"))
                                .andExpect(jsonPath("$.errores.fecha").value("La fecha de la actividad es obligatoria"))
                                .andExpect(jsonPath("$.errores.empresaId").value("La empresa de la actividad es obligatoria"));
        }
}
