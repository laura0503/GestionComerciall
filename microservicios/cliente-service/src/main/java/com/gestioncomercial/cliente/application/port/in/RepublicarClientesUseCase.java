package com.gestioncomercial.cliente.application.port.in;

// caso de uso: volver a publicar TODAS los clientes como eventos.
// Sirve para la carga inicial de las copias (clientes de antes de Kafka) y para
// cualquier servicio nuevo que necesite conocer todos los clientes
public interface RepublicarClientesUseCase {

    // devuelve cuántas clientes se han publicado
    int republicar();
}