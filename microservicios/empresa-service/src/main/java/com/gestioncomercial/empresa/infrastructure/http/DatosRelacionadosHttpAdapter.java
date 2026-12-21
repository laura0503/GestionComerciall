package com.gestioncomercial.empresa.infrastructure.http;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.gestioncomercial.empresa.application.port.out.DatosRelacionadosPort;

// responde "¿tiene contactos / proyectos / citas?" PREGUNTANDO por HTTP:
//   - contactos y proyectos → al monolito (8080)
//   - citas               → a cita-service (8082)
//
// Si alguno de los dos está caído, RestClient lanza una excepción → la empresa NO se borra (500).
// Es lo seguro: mejor no borrar que borrar una empresa que quizá tiene datos relacionados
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
    public boolean tieneContactos(Long empresaId) {
        return preguntar(gestionComercialClient, "/internal/empresas/{id}/tiene-contactos", empresaId);
    }

    @Override
    public boolean tieneProyectos(Long empresaId) {
        return preguntar(gestionComercialClient, "/internal/empresas/{id}/tiene-proyectos", empresaId);
    }

    @Override
    public boolean tieneCitas(Long empresaId) {
        return preguntar(citaServiceClient, "/internal/empresas/{id}/tiene-citas", empresaId);
    }

    // las tres preguntas son iguales: GET a una URL que responde true o false.
    // Solo cambia A QUIÉN se pregunta (el cliente)
    private boolean preguntar(RestClient cliente, String uri, Long empresaId) {
        Boolean respuesta = cliente.get()
                .uri(uri, empresaId)
                .retrieve()
                .body(Boolean.class); // "true" / "false" → Boolean
        return Boolean.TRUE.equals(respuesta); // si llegara vacío (null), cuenta como false
    }
}
