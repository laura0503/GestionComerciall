package com.gestioncomercial.empresa.application.port.in;

// caso de uso: volver a publicar TODAS las empresas como eventos.
// Sirve para la carga inicial de las copias (empresas de antes de Kafka) y para
// cualquier servicio nuevo que necesite conocer todas las empresas
public interface RepublicarEmpresasUseCase {

    // devuelve cuántas empresas se han publicado
    int republicar();
}