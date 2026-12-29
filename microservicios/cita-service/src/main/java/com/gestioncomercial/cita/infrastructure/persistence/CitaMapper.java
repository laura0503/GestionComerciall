package com.gestioncomercial.cita.infrastructure.persistence;

import com.gestioncomercial.cita.domain.model.Cita;

// traductor entre el dominio y la tabla
public class CitaMapper {

    private CitaMapper() {
        // constructor privado: solo tiene métodos static, no se crean objetos
    }

    // dominio → tabla (para guardar)
    public static CitaEntity aEntity(Cita a) {
        return new CitaEntity(a.getId(), a.getTipo(), a.getAsunto(), a.getDescripcion(), a.getFecha(),
                a.isCompletada(), a.getClienteId(), a.getResponsable());
    }

    // tabla → dominio (al leer)
    public static Cita aDominio(CitaEntity e) {
        return new Cita(e.getId(), e.getTipo(), e.getAsunto(), e.getDescripcion(), e.getFecha(),
                e.isCompletada(), e.getClienteId(), e.getResponsable());
    }
}
