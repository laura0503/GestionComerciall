package com.gestioncomercial.empresa.infrastructure.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

import com.gestioncomercial.empresa.infrastructure.messaging.EventosEmpresaKafkaAdapter;

// crea el topic "empresas" al arrancar (si ya existe, no hace nada)
@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic topicEmpresas() {
        return TopicBuilder.name(EventosEmpresaKafkaAdapter.TOPIC)
                .partitions(3) // 3 "filas": eventos de empresas distintas se pueden procesar en paralelo
                .replicas(1) // un solo nodo de Kafka: una sola copia
                // COMPACTADO: Kafka guarda para siempre el ÚLTIMO evento de cada empresa
                // (clave).
                // Un servicio nuevo puede leer el topic desde el principio y conocer TODAS las
                // empresas
                .compact()
                .build();
    }
}