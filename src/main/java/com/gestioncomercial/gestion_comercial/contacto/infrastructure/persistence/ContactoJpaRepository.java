package com.gestioncomercial.gestion_comercial.contacto.infrastructure.persistence;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

// Spring Data (antes se llamaba ContactoRepository)
public interface ContactoJpaRepository extends JpaRepository<ContactoEntity, Long> {

    List<ContactoEntity> findByClienteId(Long clienteId);

    // ¿tiene el cliente algún contacto? → true / false
    boolean existsByClienteId(Long clienteId);
}
