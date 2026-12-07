package com.gestioncomercial.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.sun.net.httpserver.HttpServer;

// comprueba que cada URL llega al servicio que le toca.
// Sobre todo las "trampas": /api/empresas/{id}/actividades empieza por /api/empresas
// pero NO es de empresa-service. Si alguien cambia el orden de las rutas, este test falla.
//
// No hace falta arrancar los servicios de verdad: se crean 3 servidores falsos
// (con el HttpServer que trae Java) que solo responden su nombre
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayRutasTest {

    private static final HttpServer MONOLITO = servidorFalso("monolito");
    private static final HttpServer EMPRESA_SERVICE = servidorFalso("empresa-service");
    private static final HttpServer ACTIVIDAD_SERVICE = servidorFalso("actividad-service");

    // el gateway del test apunta a los servidores falsos, no a localhost:8080...
    @DynamicPropertySource
    static void direcciones(DynamicPropertyRegistry propiedades) {
        propiedades.add("gestion-comercial.url", () -> url(MONOLITO));
        propiedades.add("empresa-service.url", () -> url(EMPRESA_SERVICE));
        propiedades.add("actividad-service.url", () -> url(ACTIVIDAD_SERVICE));
    }

    @Value("${local.server.port}")
    private int puertoGateway;

    @ParameterizedTest(name = "{0} {1} → {2}")
    @DisplayName("Cada URL va al servicio que le toca")
    @CsvSource({
            // las trampas: empiezan por /api/empresas pero NO son de empresa-service
            "GET,    /api/empresas/7/actividades,     actividad-service",
            "GET,    /api/empresas/7/contactos,       monolito",
            "GET,    /api/empresas/7/oportunidades,   monolito",
            // empresas
            "GET,    /api/empresas,                   empresa-service",
            "GET,    /api/empresas/7,                 empresa-service",
            "GET,    /api/empresas/buscar,            empresa-service",
            "POST,   /api/empresas/lote,              empresa-service",
            "DELETE, /api/empresas/7,                 empresa-service",
            // actividades
            "GET,    /api/actividades/vencidas,       actividad-service",
            "PATCH,  /api/actividades/3/completar,    actividad-service",
            // monolito
            "POST,   /api/auth/login,                 monolito",
            "GET,    /api/usuarios,                   monolito",
            "PATCH,  /api/usuarios/3/rol,             monolito",
            "GET,    /api/contactos,                  monolito",
            "GET,    /api/oportunidades/2,            monolito",
            "GET,    /v3/api-docs,                    monolito"
    })
    void enrutaAlServicioCorrecto(String metodo, String ruta, String servicioEsperado) throws Exception {
        HttpResponse<String> respuesta = pedir(metodo, ruta);

        assertEquals(200, respuesta.statusCode());
        assertEquals(servicioEsperado, respuesta.body());
    }

    @ParameterizedTest(name = "{0} → {1} recibe {2}")
    @DisplayName("La documentación de cada microservicio llega a su /v3/api-docs (filtro SetPath)")
    @CsvSource({
            "/docs/empresa-service,   empresa-service,   /v3/api-docs",
            "/docs/actividad-service, actividad-service, /v3/api-docs"
    })
    void documentacionDeLosMicroservicios(String ruta, String servicioEsperado, String rutaRecibida)
            throws Exception {
        HttpResponse<String> respuesta = pedir("GET", ruta);

        assertEquals(servicioEsperado, respuesta.body());
        // el servidor falso devuelve en X-Ruta la ruta que le llegó de verdad
        assertEquals(rutaRecibida, respuesta.headers().firstValue("X-Ruta").orElse(null));
    }

    @ParameterizedTest(name = "{0} → 404")
    @DisplayName("Los endpoints /internal no son accesibles desde el gateway")
    @CsvSource({
            "/internal/empresas/7/tiene-contactos",
            "/internal/empresas/7/tiene-actividades"
    })
    void internosNoAccesibles(String ruta) throws Exception {
        assertEquals(404, pedir("GET", ruta).statusCode());
    }

    @Test
    @DisplayName("Si un servicio no contesta, el gateway corta a los 5 s (read-timeout) y responde 504")
    void timeoutSiElServicioNoContesta() throws Exception {
        long inicio = System.currentTimeMillis();
        HttpResponse<String> respuesta = pedir("GET", "/api/contactos/lento"); // el falso tarda 8 s
        long segundos = (System.currentTimeMillis() - inicio) / 1000;

        assertEquals(504, respuesta.statusCode()); // 504 Gateway Timeout
        assertTrue(segundos < 7, "el gateway ha esperado " + segundos + " s: el timeout no funciona");
    }

    @AfterAll
    static void pararServidoresFalsos() {
        MONOLITO.stop(0);
        EMPRESA_SERVICE.stop(0);
        ACTIVIDAD_SERVICE.stop(0);
    }

    // ---------- ayudas ----------

    private HttpResponse<String> pedir(String metodo, String ruta) throws Exception {
        HttpRequest peticion = HttpRequest.newBuilder(URI.create("http://localhost:" + puertoGateway + ruta))
                .method(metodo, HttpRequest.BodyPublishers.noBody())
                .build();
        return HttpClient.newHttpClient().send(peticion, HttpResponse.BodyHandlers.ofString());
    }

    // servidor que responde 200 y su nombre a CUALQUIER petición, en un puerto libre.
    // En la cabecera X-Ruta devuelve la ruta que le ha llegado (para comprobar SetPath)
    private static HttpServer servidorFalso(String nombre) {
        try {
            HttpServer servidor = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            servidor.createContext("/", intercambio -> {
                if (intercambio.getRequestURI().getPath().endsWith("/lento")) {
                    dormir(8000); // simula un servicio colgado
                }
                byte[] cuerpo = nombre.getBytes(StandardCharsets.UTF_8);
                intercambio.getResponseHeaders().add("X-Ruta", intercambio.getRequestURI().getPath());
                intercambio.sendResponseHeaders(200, cuerpo.length);
                intercambio.getResponseBody().write(cuerpo);
                intercambio.close();
            });
            servidor.start();
            return servidor;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void dormir(long milisegundos) {
        try {
            Thread.sleep(milisegundos);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static String url(HttpServer servidor) {
        return "http://localhost:" + servidor.getAddress().getPort();
    }
}
