package com.gestioncomercial.gestion_comercial.usuario.domain.model;

// qué puede hacer cada usuario del estudio
public enum Rol {
    ADMIN,     // dirección: puede todo, incluidos los usuarios y cualquier borrado
    DISENADOR, // crea y edita clientes, proyectos, espacios y citas; borra solo espacios y contactos
    MONTADOR   // solo mira: no crea, ni edita, ni borra
}
