package com.gestioncomercial.empresa.infrastructure.persistence;

import org.springframework.stereotype.Component;

import com.gestioncomercial.empresa.application.port.out.DatosRelacionadosPort;

// PROVISIONAL: empresa-service no puede ver las tablas de contactos, oportunidades ni actividades
// (están en la BD del monolito). De momento responde "no tiene";
// en el siguiente paso lo cambiaremos por llamadas HTTP.
@Component
public class DatosRelacionadosProvisionalAdapter implements DatosRelacionadosPort {

    @Override
    public boolean tieneContactos(Long empresaId) {
        return false;
    }

    @Override
    public boolean tieneOportunidades(Long empresaId) {
        return false;
    }

    @Override
    public boolean tieneActividades(Long empresaId) {
        return false;
    }
}