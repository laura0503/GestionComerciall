package com.gestioncomercial.empresa.infrastructure;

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

import com.gestioncomercial.empresa.application.port.out.DatosRelacionadosPort;
import com.gestioncomercial.empresa.application.port.out.EventosEmpresaPort;
import com.jayway.jsonpath.JsonPath;

// tests de integración con un PostgreSQL DE VERDAD (Testcontainers), no con H2:
// HTTP → controller → servicio → adaptador JPA → PostgreSQL, con las tablas creadas por FLYWAY.
// Si una migración SQL está mal, o no coincide con las @Entity (ddl-auto=validate), estos tests fallan
// spring.kafka.admin.auto-create=false: en estos tests no hay Kafka; no intentar crear el topic al arrancar
@SpringBootTest(properties = { "jwt.secreto=clave-de-tests-con-al-menos-32-caracteres",
        "spring.kafka.admin.auto-create=false" })
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN") // usuario fingido ADMIN: puede borrar
@Transactional // cada test deshace sus cambios al terminar: los tests no se pisan entre ellos
@Testcontainers // busca los @Container: los arranca antes de los tests y los borra después
class EmpresaIntegrationTest {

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

    // sustituye al adaptador HTTP: los tests no preguntan de verdad al monolito ni a actividad-service.
    // Si no se le dice nada, un mock devuelve false → "no tiene nada relacionado"
    @MockitoBean
    private DatosRelacionadosPort datosRelacionados;

    // sustituye al adaptador Kafka: aquí se prueba la API y PostgreSQL, no Kafka
    // (Kafka se prueba aparte, con su propio contenedor)
    @MockitoBean
    private EventosEmpresaPort eventos;

    // crea una empresa por la API y devuelve su id
    private long crear(String nombre, String sector, String provincia) throws Exception {
        String json = """
                { "nombre": "%s", "sector": "%s", "provincia": "%s", "estado": "Cliente" }
                """.formatted(nombre, sector, provincia);
        String respuesta = mockMvc.perform(post("/api/empresas").contentType(MediaType.APPLICATION_JSON).content(json))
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
    @DisplayName("POST crea la empresa en PostgreSQL y GET /{id} la devuelve")
    void crearYConsultar() throws Exception {
        long id = crear("Acme", "Tecnología", "Madrid");

        mockMvc.perform(get("/api/empresas/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Acme"))
                .andExpect(jsonPath("$.provincia").value("Madrid"));
    }

    @Test
    @DisplayName("GET /api/empresas pagina y ordena en PostgreSQL (LIMIT/OFFSET y ORDER BY reales)")
    void listarPaginado() throws Exception {
        crear("Delta", "Retail", "Sevilla");
        crear("Alfa", "Retail", "Madrid");
        crear("Charlie", "Retail", "Madrid");
        crear("Bravo", "Retail", "Bilbao");

        // ordenadas por nombre, de 2 en 2 → página 1 = Charlie y Delta
        mockMvc.perform(get("/api/empresas").param("page", "1").param("size", "2").param("sort", "nombre"))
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
        crear("Acme Madrid", "Tecnología", "Madrid");
        crear("Acme Sevilla", "Tecnología", "Sevilla");
        crear("Otra Madrid", "Tecnología", "Madrid");

        // "aCmE" en minúsculas/mayúsculas mezcladas: lower(...) LIKE '%acme%' en PostgreSQL
        mockMvc.perform(get("/api/empresas/buscar").param("nombre", "aCmE").param("provincia", "Madrid"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido", hasSize(1)))
                .andExpect(jsonPath("$.contenido[0].nombre").value("Acme Madrid"));
    }

    @Test
    @DisplayName("DELETE de una empresa con contactos responde 409 y NO la borra")
    void borrarConRelacionados() throws Exception {
        long id = crear("Acme", "Tecnología", "Madrid");
        when(datosRelacionados.tieneContactos(anyLong())).thenReturn(true);

        mockMvc.perform(delete("/api/empresas/" + id))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/api/empresas/" + id))
                .andExpect(status().isOk()); // sigue ahí
    }

    @Test
    @DisplayName("DELETE de una empresa sin nada relacionado la borra y después da 404")
    void borrarSinRelacionados() throws Exception {
        long id = crear("Acme", "Tecnología", "Madrid");

        mockMvc.perform(delete("/api/empresas/" + id))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/empresas/" + id))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST con todos los campos vacíos (@Valid) → 400 con los 4 errores a la vez")
    void crearConDatosNoValidos() throws Exception {
        mockMvc.perform(post("/api/empresas").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Hay datos no válidos"))
                .andExpect(jsonPath("$.errores.nombre").value("El nombre de la empresa es obligatorio"))
                .andExpect(jsonPath("$.errores.sector").value("El sector de la empresa es obligatorio"))
                .andExpect(jsonPath("$.errores.provincia").value("La provincia de la empresa es obligatoria"))
                .andExpect(jsonPath("$.errores.estado").value("El estado de la empresa es obligatorio"));
    }

    @Test
    @DisplayName("Los demás errores NO llevan el campo 'errores' (404 normal)")
    void errorNormalSinCampoErrores() throws Exception {
        mockMvc.perform(get("/api/empresas/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errores").doesNotExist());
    }
}
