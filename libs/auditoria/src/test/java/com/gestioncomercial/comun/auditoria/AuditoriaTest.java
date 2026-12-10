package com.gestioncomercial.comun.auditoria;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.AuditorAware;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

// Sin @Transactional: el UPDATE tiene que hacerse mientras el usuario sigue en el contexto
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@Testcontainers
class AuditoriaTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private NotaRepository notas;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private AuditorAware<String> auditor;

    private void conectadoComo(String email) {
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken
                .authenticated(email, null, List.of(new SimpleGrantedAuthority("ROLE_COMERCIAL"))));
    }

    private Map<String, Object> auditoriaDe(Long id) {
        return jdbc.queryForMap(
                "SELECT creado_por, creado_en, modificado_por, modificado_en FROM nota WHERE id = ?", id);
    }

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
        notas.deleteAll();
    }

    @Test
    @DisplayName("al crear una fila se guarda quién la creó y cuándo")
    void alCrear() {
        conectadoComo("ana@acme.com");

        notas.save(new NotaEntity(1L, "primera"));

        Map<String, Object> fila = auditoriaDe(1L);
        assertThat(fila.get("creado_por")).isEqualTo("ana@acme.com");
        assertThat(fila.get("creado_en")).isNotNull();
        assertThat(fila.get("modificado_por")).isEqualTo("ana@acme.com");
        assertThat(fila.get("modificado_en")).isNotNull();
    }

    @Test
    @DisplayName("al modificarla otro usuario, cambia 'modificado_por' pero NO quién la creó")
    void alModificar() {
        conectadoComo("ana@acme.com");
        notas.save(new NotaEntity(1L, "primera"));
        Object creadoEnAntes = auditoriaDe(1L).get("creado_en");

        // entidad nueva con el mismo id, como hacen los adaptadores
        conectadoComo("luis@acme.com");
        notas.save(new NotaEntity(1L, "corregida"));

        Map<String, Object> fila = auditoriaDe(1L);
        assertThat(fila.get("creado_por")).isEqualTo("ana@acme.com");
        assertThat(fila.get("creado_en")).isEqualTo(creadoEnAntes);
        assertThat(fila.get("modificado_por")).isEqualTo("luis@acme.com");
    }

    @Test
    @DisplayName("sin usuario (un evento de Kafka, el arranque...) se apunta 'sistema'")
    void sinUsuario() {
        notas.save(new NotaEntity(1L, "desde Kafka"));

        assertThat(auditor.getCurrentAuditor()).contains("sistema");
        assertThat(auditoriaDe(1L).get("creado_por")).isEqualTo("sistema");
    }
}
