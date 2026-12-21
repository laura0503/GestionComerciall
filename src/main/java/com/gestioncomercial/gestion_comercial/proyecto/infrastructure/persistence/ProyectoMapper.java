package com.gestioncomercial.gestion_comercial.proyecto.infrastructure.persistence;

import com.gestioncomercial.gestion_comercial.contacto.infrastructure.persistence.ContactoEntity;
import com.gestioncomercial.gestion_comercial.proyecto.domain.model.Proyecto;

// traductor entre el dominio (ids) y la tabla (clienteId + @ManyToOne contacto)
public class ProyectoMapper {

    private ProyectoMapper() {
    }

    // dominio → tabla. El clienteId va tal cual; el contacto llega ya preparado desde el adaptador
    public static ProyectoEntity aEntity(Proyecto o, ContactoEntity contacto) {
        return new ProyectoEntity(o.getId(), o.getTitulo(), o.getImporte(), o.getFase(),
                o.getFechaEntrega(), o.getClienteId(), contacto);
    }

    // tabla → dominio: de los objetos solo nos quedamos con los ids
    public static Proyecto aDominio(ProyectoEntity e) {
        Long contactoId = e.getContacto() != null ? e.getContacto().getId() : null; // el contacto es opcional
        return new Proyecto(e.getId(), e.getTitulo(), e.getImporte(), e.getFase(), e.getFechaEntrega(),
                e.getClienteId(), contactoId);
    }
}
