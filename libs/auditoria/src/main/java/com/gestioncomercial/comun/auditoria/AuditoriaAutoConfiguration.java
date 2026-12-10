package com.gestioncomercial.comun.auditoria;

import java.util.Optional;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

// Se carga sola en los servicios que usan la librería (registrada en META-INF/spring/...imports)
@AutoConfiguration
@EnableJpaAuditing
public class AuditoriaAutoConfiguration {

    // Usuario actual: el email del token JWT, o "sistema" si no hay (eventos de Kafka, arranque...).
    // Un servicio puede definir su propio AuditorAware y este no se crea.
    @Bean
    @ConditionalOnMissingBean(AuditorAware.class)
    public AuditorAware<String> auditor() {
        return () -> {
            Authentication usuario = SecurityContextHolder.getContext().getAuthentication();
            if (usuario == null || !usuario.isAuthenticated() || "anonymousUser".equals(usuario.getName())) {
                return Optional.of("sistema");
            }
            return Optional.of(usuario.getName());
        };
    }
}
