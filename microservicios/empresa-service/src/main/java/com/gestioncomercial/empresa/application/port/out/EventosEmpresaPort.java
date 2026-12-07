package com.gestioncomercial.empresa.application.port.out;

import com.gestioncomercial.empresa.domain.model.Empresa;

// avisar a otros servicios de lo que HA PASADO con las empresas.
// El núcleo solo dice "ha pasado esto": no sabe que detrás está Kafka
// (mañana podría ser RabbitMQ y el núcleo no cambiaría)
public interface EventosEmpresaPort {

    void empresaCreada(Empresa empresa);

    void empresaActualizada(Empresa empresa);

    void empresaBorrada(Long empresaId);
}