package com.gestioncomercial.cita;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// el punto de arranque de cita-service (puerto 8082, base de datos citadb)
@SpringBootApplication
public class CitaServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(CitaServiceApplication.class, args);
    }
}