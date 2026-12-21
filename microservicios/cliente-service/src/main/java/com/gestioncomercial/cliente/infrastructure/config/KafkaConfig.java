package com.gestioncomercial.cliente.infrastructure.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

import com.gestioncomercial.cliente.infrastructure.messaging.EventosClienteKafkaAdapter;

// crea el topic "clientes" al arrancar (si ya existe, no hace nada)
@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic topicClientes() {
        return TopicBuilder.name(EventosClienteKafkaAdapter.TOPIC)
                .partitions(3) // 3 "filas": eventos de clientes distintas se pueden procesar en paralelo
                .replicas(1) // un solo nodo de Kafka: una sola copia
                // COMPACTADO: Kafka guarda para siempre el ÚLTIMO evento de cada cliente
                // (clave).
                // Un servicio nuevo puede leer el topic desde el principio y conocer TODAS las
                // clientes
                .compact()
                .build();
    }
}