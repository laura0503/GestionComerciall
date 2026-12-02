package com.gestioncomercial.gestion_comercial.oportunidad.infrastructure.http;

import java.util.Optional;

import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import com.gestioncomercial.gestion_comercial.oportunidad.application.port.out.EmpresaDeOportunidadPort;

// responde "¿cómo se llama la empresa X?" PREGUNTANDO a empresa-service por HTTP.
// Ya no lee la tabla empresas: esa tabla es del microservicio
@Component
public class EmpresaDeOportunidadHttpAdapter implements EmpresaDeOportunidadPort {

    private final RestClient empresaServiceClient;

    public EmpresaDeOportunidadHttpAdapter(RestClient empresaServiceClient) {
        this.empresaServiceClient = empresaServiceClient;
    }

    @Override
    public Optional<String> buscarNombre(Long empresaId) {
        try {
            EmpresaRemota empresa = empresaServiceClient.get()      // petición GET
                    .uri("/api/empresas/{id}", empresaId)           // → http://localhost:8081/api/empresas/5
                    .retrieve()                                     // la envía
                    .body(EmpresaRemota.class);                     // JSON → EmpresaRemota
            return Optional.ofNullable(empresa).map(EmpresaRemota::nombre);
        } catch (HttpClientErrorException.NotFound e) {
            // el 8081 respondió 404 → la empresa no existe → Optional vacío
            return Optional.empty();
        }
    }
}
