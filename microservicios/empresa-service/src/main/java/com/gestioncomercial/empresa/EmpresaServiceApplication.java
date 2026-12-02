package com.gestioncomercial.empresa;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// el punto de arranque de ESTE microservicio (independiente del monolito)
@SpringBootApplication
public class EmpresaServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(EmpresaServiceApplication.class, args);
    }
}