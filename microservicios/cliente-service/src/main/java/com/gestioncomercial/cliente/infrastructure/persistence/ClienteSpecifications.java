package com.gestioncomercial.cliente.infrastructure.persistence;

import org.springframework.data.jpa.domain.Specification;

//root	La entidad -- > la entidad Clientes, como si fuera la tabla
//query	--> la consulta entera (el SELECT ... FROM ... WHERE ... ORDER BY); aquí no se usa
//cb	Una comparación	--> es la fábrica que crea las comparaciones
public class ClienteSpecifications {
    public static Specification<ClienteEntity> nombreContiene(String nombre) {
        return (root, query, cb) -> {
            if (nombre == null || nombre.isBlank()) {
                return cb.conjunction(); // condición siempre verdadera: no filtra
            }
            return cb.like(cb.lower(root.get("nombre")), "%" + nombre.toLowerCase() + "%");
        };
        // "Contiene": % significa "cualquier cosa delante o detrás"

    }

    // WHERE provincia = ?

    public static Specification<ClienteEntity> conProvincia(String provincia) {
        return (root, query, cb) -> {
            if (provincia == null || provincia.isBlank()) {
                return cb.conjunction();
            }
            return cb.equal(root.get("provincia"), provincia);
        };
    }


}
