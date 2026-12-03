package com.gestioncomercial.empresa.infrastructure.http;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.gestioncomercial.empresa.application.port.out.DatosRelacionadosPort;

// responde "¿tiene contactos / oportunidades / actividades?" PREGUNTANDO por HTTP:
//   - contactos y oportunidades → al monolito (8080)
//   - actividades               → a actividad-service (8082)
//
// Si alguno de los dos está caído, RestClient lanza una excepción → la empresa NO se borra (500).
// Es lo seguro: mejor no borrar que borrar una empresa que quizá tiene datos relacionados
@Component
public class DatosRelacionadosHttpAdapter implements DatosRelacionadosPort {

    private final RestClient gestionComercialClient;
    private final RestClient actividadServiceClient;

    // hay dos RestClient: @Qualifier dice cuál va en cada parámetro
    public DatosRelacionadosHttpAdapter(
            @Qualifier("gestionComercialClient") RestClient gestionComercialClient,
            @Qualifier("actividadServiceClient") RestClient actividadServiceClient) {
        this.gestionComercialClient = gestionComercialClient;
        this.actividadServiceClient = actividadServiceClient;
    }

    @Override
    public boolean tieneContactos(Long empresaId) {
        return preguntar(gestionComercialClient, "/internal/empresas/{id}/tiene-contactos", empresaId);
    }

    @Override
    public boolean tieneOportunidades(Long empresaId) {
        return preguntar(gestionComercialClient, "/internal/empresas/{id}/tiene-oportunidades", empresaId);
    }

    @Override
    public boolean tieneActividades(Long empresaId) {
        return preguntar(actividadServiceClient, "/internal/empresas/{id}/tiene-actividades", empresaId);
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
