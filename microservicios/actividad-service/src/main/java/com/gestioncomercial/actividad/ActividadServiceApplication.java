package com.gestioncomercial.actividad;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// el punto de arranque de actividad-service (puerto 8082, base de datos actividaddb)
@SpringBootApplication
public class ActividadServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(ActividadServiceApplication.class, args);
    }
}