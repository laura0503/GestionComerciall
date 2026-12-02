package com.gestioncomercial.gestion_comercial.actividad.infrastructure.http;

import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import com.gestioncomercial.gestion_comercial.actividad.application.port.out.EmpresaConsultaPort;

// responde "¿existe la empresa?" PREGUNTANDO a empresa-service por HTTP.
// Aquí NO hace falta un record EmpresaRemota: solo importa si el 8081 responde 200 o 404,
// el contenido del JSON nos da igual
@Component
public class EmpresaConsultaHttpAdapter implements EmpresaConsultaPort {

    private final RestClient empresaServiceClient;

    public EmpresaConsultaHttpAdapter(RestClient empresaServiceClient) {
        this.empresaServiceClient = empresaServiceClient;
    }

    @Override
    public boolean existeEmpresa(Long empresaId) {
        try {
            empresaServiceClient.get()
                    .uri("/api/empresas/{id}", empresaId)
                    .retrieve()
                    .toBodilessEntity(); // envía la petición e ignora el cuerpo de la respuesta
            return true;                 // respondió 200 → existe
        } catch (HttpClientErrorException.NotFound e) {
            return false;                // respondió 404 → no existe
        }
    }
}
