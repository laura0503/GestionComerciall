package com.gestioncomercial.cliente.infrastructure.messaging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.Config;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.config.ConfigResource;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.gestioncomercial.cliente.application.port.out.EventosClientePort;
import com.gestioncomercial.cliente.domain.model.Cliente;
import com.jayway.jsonpath.JsonPath;

// el adaptador que PUBLICA los eventos, contra un Kafka DE VERDAD (Testcontainers):
// comprueba que llegan al topic "clientes", con la clave y el JSON que esperan los demás servicios.
// Ese JSON es el "contrato": si alguien lo rompe, el monolito y cita-service dejarían de entenderlo
@SpringBootTest(properties = "jwt.secreto=clave-de-tests-con-al-menos-32-caracteres")
@Testcontainers
class EventosClienteKafkaAdapterTest {

    // el MISMO Kafka que en docker-compose.yml. @ServiceConnection rellena spring.kafka.bootstrap-servers
    @Container
    @ServiceConnection
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:4.4.0");

    // la aplicación entera arranca (necesita su base de datos aunque aquí no se use)
    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    // el adaptador REAL (EventosClienteKafkaAdapter), tal y como lo usa ClienteService
    @Autowired
    private EventosClientePort eventos;

    @Test
    @DisplayName("ClienteCreado llega al topic con la clave = id y el JSON completo")
    void publicaClienteCreado() {
        eventos.clienteCreado(new Cliente(42L, "Acme", "600111222", "acme@email.com", "Madrid"));

        ConsumerRecord<String, String> mensaje = leerMensajesDelCliente("42", 1).get(0);
        String json = mensaje.value();

        assertEquals("42", mensaje.key());
        assertEquals("ClienteCreado", JsonPath.read(json, "$.tipo"));
        assertEquals(42, (Integer) JsonPath.read(json, "$.clienteId"));
        assertEquals("Acme", JsonPath.read(json, "$.nombre"));
        assertEquals("600111222", JsonPath.read(json, "$.telefono"));
        assertEquals("acme@email.com", JsonPath.read(json, "$.email"));
        assertEquals("Madrid", JsonPath.read(json, "$.provincia"));
        // sin cabeceras con el nombre de la clase Java: los otros servicios no la tienen
        assertNull(mensaje.headers().lastHeader("__TypeId__"));
    }

    @Test
    @DisplayName("Los eventos de un mismo cliente van a la MISMA partición, en orden")
    void mismaClienteMismaParticionEnOrden() {
        Cliente beta = new Cliente(77L, "Beta", null, null, "Sevilla");
        eventos.clienteCreado(beta);
        eventos.clienteActualizado(beta);
        eventos.clienteBorrado(77L);

        List<ConsumerRecord<String, String>> mensajes = leerMensajesDelCliente("77", 3);

        assertEquals(List.of("ClienteCreado", "ClienteActualizado", "ClienteBorrado"),
                mensajes.stream().map(m -> (String) JsonPath.read(m.value(), "$.tipo")).toList());
        assertEquals(1, mensajes.stream().map(ConsumerRecord::partition).distinct().count());
    }

    @Test
    @DisplayName("El topic 'clientes' se crea compactado y con 3 particiones")
    void topicCompactado() throws Exception {
        eventos.clienteCreado(new Cliente(1L, "Uno", null, null, "Madrid")); // asegura que existe

        try (AdminClient admin = AdminClient.create(Map.of("bootstrap.servers", kafka.getBootstrapServers()))) {
            ConfigResource topic = new ConfigResource(ConfigResource.Type.TOPIC, "clientes");
            Config config = admin.describeConfigs(List.of(topic)).all().get().get(topic);
            assertEquals("compact", config.get("cleanup.policy").value());
            assertEquals(3, admin.describeTopics(List.of("clientes")).allTopicNames().get()
                    .get("clientes").partitions().size());
        }
    }

    // lee el topic desde el principio (con un grupo nuevo cada vez) hasta encontrar
    // los mensajes de ese cliente. Espera como mucho 20 s: la publicación es asíncrona
    private List<ConsumerRecord<String, String>> leerMensajesDelCliente(String clave, int cuantos) {
        Map<String, Object> config = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "test-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        List<ConsumerRecord<String, String>> encontrados = new ArrayList<>();
        try (KafkaConsumer<String, String> consumidor = new KafkaConsumer<>(config,
                new StringDeserializer(), new StringDeserializer())) {
            consumidor.subscribe(List.of("clientes"));
            long limite = System.currentTimeMillis() + 20_000;
            while (encontrados.size() < cuantos && System.currentTimeMillis() < limite) {
                for (ConsumerRecord<String, String> mensaje : consumidor.poll(Duration.ofMillis(500))) {
                    if (clave.equals(mensaje.key())) {
                        encontrados.add(mensaje);
                    }
                }
            }
        }
        assertEquals(cuantos, encontrados.size(), "no han llegado todos los mensajes del cliente " + clave);
        return encontrados;
    }
}
