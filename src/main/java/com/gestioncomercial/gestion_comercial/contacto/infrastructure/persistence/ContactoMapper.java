package com.gestioncomercial.gestion_comercial.contacto.infrastructure.persistence;

import com.gestioncomercial.gestion_comercial.contacto.domain.model.Contacto;

// traductor entre el dominio y la tabla.
// Ahora es directo: el dominio y la tabla guardan los dos solo el empresaId
public class ContactoMapper {

    private ContactoMapper() {
    }

    // dominio → tabla
    public static ContactoEntity aEntity(Contacto contacto) {
        return new ContactoEntity(contacto.getId(), contacto.getNombre(), contacto.getApellidos(),
                contacto.getCargo(), contacto.getEmail(), contacto.getTelefono(), contacto.getEmpresaId());
    }

    // tabla → dominio
    public static Contacto aDominio(ContactoEntity entity) {
        return new Contacto(entity.getId(), entity.getNombre(), entity.getApellidos(), entity.getCargo(),
                entity.getEmail(), entity.getTelefono(), entity.getEmpresaId());
    }
}
