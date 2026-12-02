package com.gestioncomercial.empresa.infrastructure.http;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.gestioncomercial.empresa.application.port.out.DatosRelacionadosPort;

// responde "¿tiene contactos / oportunidades / actividades?" PREGUNTANDO al monolito por HTTP.
// Sustituye al DatosRelacionadosProvisionalAdapter, que siempre decía "no".
//
// Si el monolito está caído, RestClient lanza una excepción → la empresa NO se borra (500).
// Es lo seguro: mejor no borrar que borrar una empresa que quizá tiene contactos
@Component
public class DatosRelacionadosHttpAdapter implements DatosRelacionadosPort {

    private final RestClient gestionComercialClient;

    public DatosRelacionadosHttpAdapter(RestClient gestionComercialClient) {
        this.gestionComercialClient = gestionComercialClient;
    }

    @Override
    public boolean tieneContactos(Long empresaId) {
        return preguntar("/internal/empresas/{id}/tiene-contactos", empresaId);
    }

    @Override
    public boolean tieneOportunidades(Long empresaId) {
        return preguntar("/internal/empresas/{id}/tiene-oportunidades", empresaId);
    }

    @Override
    public boolean tieneActividades(Long empresaId) {
        return preguntar("/internal/empresas/{id}/tiene-actividades", empresaId);
    }

    // las tres preguntas son iguales: GET a una URL que responde true o false
    private boolean preguntar(String uri, Long empresaId) {
        Boolean respuesta = gestionComercialClient.get()
                .uri(uri, empresaId)
                .retrieve()
                .body(Boolean.class); // "true" / "false" → Boolean
        return Boolean.TRUE.equals(respuesta); // si llegara vacío (null), cuenta como false
    }
}
