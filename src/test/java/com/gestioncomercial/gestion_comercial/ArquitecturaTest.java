package com.gestioncomercial.gestion_comercial;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

// vigila la arquitectura hexagonal: si una clase usa algo que no debe, el test falla y dice cuál.
// No arranca Spring ni la base de datos: solo mira las clases compiladas
class ArquitecturaTest {

    private static final JavaClasses CLASES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.gestioncomercial.gestion_comercial");

    @Test
    @DisplayName("El núcleo (domain y application) es Java puro: ni Spring, ni JPA, ni infraestructura")
    void nucleoSinFrameworks() {
        noClasses().that().resideInAnyPackage("..domain..", "..application..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "org.springframework..", "jakarta..", "org.hibernate..", "..infrastructure..")
                .check(CLASES);
    }

    @Test
    @DisplayName("El dominio no conoce los casos de uso ni los puertos")
    void dominioNoConoceAplicacion() {
        noClasses().that().resideInAPackage("..domain..")
                .should().dependOnClassesThat().resideInAPackage("..application..")
                .check(CLASES);
    }

    @Test
    @DisplayName("Los controllers entran por los casos de uso (port.in): ni BD, ni services, ni puertos de salida")
    void controllersPorCasosDeUso() {
        noClasses().that().resideInAPackage("..infrastructure.web..").or().haveSimpleNameEndingWith("Controller")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "..infrastructure.persistence..", "..application.service..", "..application.port.out..")
                .check(CLASES);
    }

    @Test
    @DisplayName("Cada cosa en su sitio: entidades, casos de uso y puertos")
    void cadaCosaEnSuSitio() {
        classes().that().areAnnotatedWith("jakarta.persistence.Entity")
                .should().resideInAPackage("..infrastructure.persistence..").check(CLASES);
        classes().that().haveSimpleNameEndingWith("UseCase")
                .should().resideInAPackage("..application.port.in..").andShould().beInterfaces().check(CLASES);
        classes().that().haveSimpleNameEndingWith("Port")
                .should().resideInAPackage("..application.port.out..").andShould().beInterfaces().check(CLASES);
    }
}
