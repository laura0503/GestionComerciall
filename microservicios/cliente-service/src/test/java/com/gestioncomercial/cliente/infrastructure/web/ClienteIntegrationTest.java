package com.gestioncomercial.cliente.infrastructure.web;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.gestioncomercial.cliente.application.port.out.DatosRelacionadosPort;
import com.gestioncomercial.cliente.application.port.out.EventosClientePort;
import com.jayway.jsonpath.JsonPath;

// tests de integración con un PostgreSQL DE VERDAD (Testcontainers), no con H2:
// HTTP → controller → servicio → adaptador JPA → PostgreSQL, con las tablas creados por FLYWAY.
// Si una migración SQL está mal, o no coincide con las @Entity (ddl-auto=validate), estos tests fallan
// spring.kafka.admin.auto-create=false: en estos tests no hay Kafka; no intentar crear el topic al arrancar
@SpringBootTest(properties = { "jwt.secreto=clave-de-tests-con-al-menos-32-caracteres",
        "spring.kafka.admin.auto-create=false" })
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN") // usuario fingido ADMIN: puede borrar
@Transactional // cada test deshace sus cambios al terminar: los tests no se pisan entre ellos
@Testcontainers // busca los @Container: los arranca antes de los tests y los borra después
class ClienteIntegrationTest {

    // el MISMO PostgreSQL que en docker-compose.yml (postgres:17).
    // static = un solo contenedor para todos los tests de la clase (arrancarlo tarda unos segundos).
    // @ServiceConnection: Spring usa la URL, el usuario y la contraseña de ESTE contenedor
    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private Flyway flyway;

    // sustituye al adaptador HTTP: los tests no preguntan de verdad al monolito ni a cita-service.
    // Si no se le dice nada, un mock devuelve false → "no tiene nada relacionado"
    @MockitoBean
    private DatosRelacionadosPort datosRelacionados;

    // sustituye al adaptador Kafka: aquí se prueba la API y PostgreSQL, no Kafka
    // (Kafka se prueba aparte, con su propio contenedor)
    @MockitoBean
    private EventosClientePort eventos;

    // crea un cliente por la API y devuelve su id
    private long crear(String nombre, String provincia) throws Exception {
        String json = """
                { "nombre": "%s", "telefono": "600111222", "provincia": "%s" }
                """.formatted(nombre, provincia);
        String respuesta = mockMvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(respuesta, "$.id")).longValue();
    }

    @Test
    @DisplayName("Flyway aplica todas las migraciones en la BD vacía")
    void flywayAplicaLasMigraciones() {
        // sin fijar la versión, para que no falle al añadir migraciones nuevas
        MigrationInfoService migraciones = flyway.info();
        assertEquals(0, migraciones.pending().length, "no debe quedar ninguna migración sin aplicar");
        assertEquals(0, jdbc.queryForObject(
                "SELECT count(*) FROM flyway_schema_history WHERE NOT success", Integer.class),
                "ninguna migración debe haber fallado");
    }

    @Test
    @DisplayName("POST crea el cliente en PostgreSQL y GET /{id} lo devuelve")
    void crearYConsultar() throws Exception {
        long id = crear("Acme", "Madrid");

        mockMvc.perform(get("/api/clientes/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Acme"))
                .andExpect(jsonPath("$.provincia").value("Madrid"));
    }

    @Test
    @DisplayName("GET /api/clientes pagina y ordena en PostgreSQL (LIMIT/OFFSET y ORDER BY reales)")
    void listarPaginado() throws Exception {
        crear("Delta", "Sevilla");
        crear("Alfa", "Madrid");
        crear("Charlie", "Madrid");
        crear("Bravo", "Bilbao");

        // ordenadas por nombre, de 2 en 2 → página 1 = Charlie y Delta
        mockMvc.perform(get("/api/clientes").param("page", "1").param("size", "2").param("sort", "nombre"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido", hasSize(2)))
                .andExpect(jsonPath("$.contenido[0].nombre").value("Charlie"))
                .andExpect(jsonPath("$.contenido[1].nombre").value("Delta"))
                .andExpect(jsonPath("$.totalElementos").value(4))
                .andExpect(jsonPath("$.totalPaginas").value(2));
    }

    @Test
    @DisplayName("GET /buscar combina filtros: nombre sin distinguir mayúsculas + provincia")
    void buscarConFiltros() throws Exception {
        crear("Acme Madrid", "Madrid");
        crear("Acme Sevilla", "Sevilla");
        crear("Otra Madrid", "Madrid");

        // "aCmE" en minúsculas/mayúsculas mezcladas: lower(...) LIKE '%acme%' en PostgreSQL
        mockMvc.perform(get("/api/clientes/buscar").param("nombre", "aCmE").param("provincia", "Madrid"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido", hasSize(1)))
                .andExpect(jsonPath("$.contenido[0].nombre").value("Acme Madrid"));
    }

    @Test
    @DisplayName("DELETE de un cliente con contactos responde 409 y NO lo borra")
    void borrarConRelacionados() throws Exception {
        long id = crear("Acme", "Madrid");
        when(datosRelacionados.tieneContactos(anyLong())).thenReturn(true);

        mockMvc.perform(delete("/api/clientes/" + id))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/api/clientes/" + id))
                .andExpect(status().isOk()); // sigue ahí
    }

    @Test
    @DisplayName("DELETE de un cliente sin nada relacionado lo borra y después da 404")
    void borrarSinRelacionados() throws Exception {
        long id = crear("Acme", "Madrid");

        mockMvc.perform(delete("/api/clientes/" + id))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/clientes/" + id))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST con todos los campos vacíos (@Valid) → 400 con los 2 errores a la vez")
    void crearConDatosNoValidos() throws Exception {
        mockMvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Hay datos no válidos"))
                .andExpect(jsonPath("$.errores.nombre").value("El nombre del cliente es obligatorio"))
                .andExpect(jsonPath("$.errores.provincia").value("La provincia del cliente es obligatoria"))
                .andExpect(jsonPath("$.errores.telefono").doesNotExist()) // opcional
                .andExpect(jsonPath("$.errores.email").doesNotExist()); // opcional
    }

    @Test
    @DisplayName("POST con un email mal escrito → 400 con el error en el campo email")
    void crearConEmailNoValido() throws Exception {
        String json = """
                { "nombre": "Marta Llano", "email": "marta-sin-arroba", "provincia": "Valladolid" }
                """;
        mockMvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.email").value("El email no tiene un formato válido"));
    }

    @Test
    @DisplayName("Los demás errores NO llevan el campo 'errores' (404 normal)")
    void errorNormalSinCampoErrores() throws Exception {
        mockMvc.perform(get("/api/clientes/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errores").doesNotExist());
    }

    @Test
    @WithMockUser(roles = "MONTADOR")
    @DisplayName("Un MONTADOR solo mira: consultar 200, crear 403")
    void montadorSoloMira() throws Exception {
        mockMvc.perform(get("/api/clientes")).andExpect(status().isOk());
        mockMvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }
}
