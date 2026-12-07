package com.gestioncomercial.actividad.infrastructure.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.gestioncomercial.actividad.infrastructure.persistence.CopiaEmpresaEntity;
import com.gestioncomercial.actividad.infrastructure.persistence.CopiaEmpresaJpaRepository;

// adaptador de ENTRADA: escucha el topic "empresas" y mantiene la copia local al día.
// Va directo al repositorio porque solo COPIA datos: no hay reglas de negocio que aplicar
@Component
public class EmpresaEventoListener {

    private static final Logger log = LoggerFactory.getLogger(EmpresaEventoListener.class);

    private final CopiaEmpresaJpaRepository copias;

    public EmpresaEventoListener(CopiaEmpresaJpaRepository copias) {
        this.copias = copias;
    }

    // groupId "actividad-service": un grupo DISTINTO al del monolito ("gestion-comercial").
    // Por eso los dos reciben TODOS los eventos, cada uno a su ritmo
    @KafkaListener(topics = "empresas", groupId = "actividad-service")
    public void recibir(EmpresaEvento evento) {
        switch (evento.tipo()) {
            // crear y actualizar hacen lo mismo: guardar id + nombre (si ya existe, lo sobrescribe)
            case "EmpresaCreada", "EmpresaActualizada" ->
                copias.save(new CopiaEmpresaEntity(evento.empresaId(), evento.nombre()));
            case "EmpresaBorrada" -> copias.deleteById(evento.empresaId());
            default -> log.warn("Evento de empresa desconocido, se ignora: {}", evento.tipo());
        }
        log.info("Copia de empresas actualizada: {} {}", evento.tipo(), evento.empresaId());
    }
}
