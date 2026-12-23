package com.gestioncomercial.gestion_comercial.espacio.application.service;

import java.util.List;

import com.gestioncomercial.gestion_comercial.espacio.application.port.in.ActualizarEspacioUseCase;
import com.gestioncomercial.gestion_comercial.espacio.application.port.in.BorrarEspacioUseCase;
import com.gestioncomercial.gestion_comercial.espacio.application.port.in.ConsultarEspaciosUseCase;
import com.gestioncomercial.gestion_comercial.espacio.application.port.in.CrearEspacioUseCase;
import com.gestioncomercial.gestion_comercial.espacio.application.port.in.DatosEspacio;
import com.gestioncomercial.gestion_comercial.espacio.application.port.out.EspacioRepositoryPort;
import com.gestioncomercial.gestion_comercial.espacio.application.port.out.ProyectoDeEspacioPort;
import com.gestioncomercial.gestion_comercial.espacio.domain.exception.EspacioNoEncontradoException;
import com.gestioncomercial.gestion_comercial.espacio.domain.model.Espacio;
import com.gestioncomercial.gestion_comercial.proyecto.domain.exception.ProyectoNoEncontradoException;

// implementa los 4 casos de uso. SIN @Service: el núcleo no conoce Spring
public class EspacioService implements CrearEspacioUseCase, ConsultarEspaciosUseCase,
        ActualizarEspacioUseCase, BorrarEspacioUseCase {

    private final EspacioRepositoryPort espacioRepository;
    private final ProyectoDeEspacioPort proyectos;

    public EspacioService(EspacioRepositoryPort espacioRepository, ProyectoDeEspacioPort proyectos) {
        this.espacioRepository = espacioRepository;
        this.proyectos = proyectos;
    }

    @Override
    public Espacio crear(Long proyectoId, DatosEspacio datos) {
        comprobarProyecto(proyectoId); // 404
        Espacio espacio = Espacio.nuevo(proyectoId, datos.tipo(), datos.nombre(), datos.colores()); // 400
        return espacioRepository.guardar(espacio);
    }

    @Override
    public List<Espacio> listar(Long proyectoId) {
        comprobarProyecto(proyectoId); // 404: un proyecto que no existe no es lo mismo que uno sin espacios
        return espacioRepository.buscarPorProyecto(proyectoId);
    }

    @Override
    public Espacio actualizar(Long proyectoId, Long espacioId, DatosEspacio datos) {
        Espacio espacio = obtener(proyectoId, espacioId); // 404
        espacio.actualizar(datos.tipo(), datos.nombre(), datos.colores()); // 400
        return espacioRepository.guardar(espacio);
    }

    @Override
    public void borrar(Long proyectoId, Long espacioId) {
        obtener(proyectoId, espacioId); // 404
        espacioRepository.borrar(espacioId);
    }

    private void comprobarProyecto(Long proyectoId) {
        if (!proyectos.existe(proyectoId)) {
            throw new ProyectoNoEncontradoException(proyectoId);
        }
    }

    // el espacio tiene que existir Y ser de ese proyecto:
    // /proyectos/1/espacios/5 no puede tocar el espacio 5 si es del proyecto 2
    private Espacio obtener(Long proyectoId, Long espacioId) {
        return espacioRepository.buscarPorId(espacioId)
                .filter(espacio -> espacio.getProyectoId().equals(proyectoId))
                .orElseThrow(() -> new EspacioNoEncontradoException(espacioId));
    }
}