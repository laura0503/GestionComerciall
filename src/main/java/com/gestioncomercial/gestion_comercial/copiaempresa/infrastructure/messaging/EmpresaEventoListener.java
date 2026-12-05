package com.gestioncomercial.gestion_comercial.copiaempresa.infrastructure.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.gestioncomercial.gestion_comercial.copiaempresa.infrastructure.persistence.CopiaEmpresaEntity;
import com.gestioncomercial.gestion_comercial.copiaempresa.infrastructure.persistence.CopiaEmpresaJpaRepository;

// adaptador de ENTRADA: escucha el topic "empresas" y mantiene la copia local al día.
// Va directo al repositorio porque solo COPIA datos: no hay reglas de negocio que aplicar
@Component
public class EmpresaEventoListener {

    private static final Logger log = LoggerFactory.getLogger(EmpresaEventoListener.class);

    private final CopiaEmpresaJpaRepository copias;

    public EmpresaEventoListener(CopiaEmpresaJpaRepository copias) {
        this.copias = copias;
    }

    // groupId "gestion-comercial": el monolito es UN grupo. Kafka recuerda hasta
    // qué evento ha leído
    @KafkaListener(topics = "empresas", groupId = "gestion-comercial")
    public void recibir(EmpresaEvento evento) {
        switch (evento.tipo()) {
            // crear y actualizar hacen lo mismo: guardar id + nombre (si ya existe, lo
            // sobrescribe)
            case "EmpresaCreada", "EmpresaActualizada" ->
                copias.save(new CopiaEmpresaEntity(evento.empresaId(), evento.nombre()));
            case "EmpresaBorrada" -> copias.deleteById(evento.empresaId());
            default -> log.warn("Evento de empresa desconocido, se ignora: {}", evento.tipo());
        }
        log.info("Copia de empresas actualizada: {} {}", evento.tipo(), evento.empresaId());
    }
}