package com.gestioncomercial.cliente.infrastructure.http;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.gestioncomercial.cliente.application.port.out.DatosRelacionadosPort;

// responde "¿tiene contactos / proyectos / citas?" PREGUNTANDO por HTTP:
//   - contactos y proyectos → al monolito (8080)
//   - citas               → a cita-service (8082)
//
// Si alguno de los dos está caído, RestClient lanza una excepción → el cliente NO se borra (500).
// Es lo seguro: mejor no borrar que borrar un cliente que quizá tiene datos relacionados
@Component
public class DatosRelacionadosHttpAdapter implements DatosRelacionadosPort {

    private final RestClient gestionComercialClient;
    private final RestClient citaServiceClient;

    // hay dos RestClient: @Qualifier dice cuál va en cada parámetro
    public DatosRelacionadosHttpAdapter(
            @Qualifier("gestionComercialClient") RestClient gestionComercialClient,
            @Qualifier("citaServiceClient") RestClient citaServiceClient) {
        this.gestionComercialClient = gestionComercialClient;
        this.citaServiceClient = citaServiceClient;
    }

    @Override
    public boolean tieneContactos(Long clienteId) {
        return preguntar(gestionComercialClient, "/internal/clientes/{id}/tiene-contactos", clienteId);
    }

    @Override
    public boolean tieneProyectos(Long clienteId) {
        return preguntar(gestionComercialClient, "/internal/clientes/{id}/tiene-proyectos", clienteId);
    }

    @Override
    public boolean tieneCitas(Long clienteId) {
        return preguntar(citaServiceClient, "/internal/clientes/{id}/tiene-citas", clienteId);
    }

    // las tres preguntas son iguales: GET a una URL que responde true o false.
    // Solo cambia A QUIÉN se pregunta (el cliente)
    private boolean preguntar(RestClient cliente, String uri, Long clienteId) {
        Boolean respuesta = cliente.get()
                .uri(uri, clienteId)
                .retrieve()
                .body(Boolean.class); // "true" / "false" → Boolean
        return Boolean.TRUE.equals(respuesta); // si llegara vacío (null), cuenta como false
    }
}
