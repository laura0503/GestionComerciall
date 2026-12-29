package com.gestioncomercial.cita.domain.model;

import java.time.LocalDateTime;

import com.gestioncomercial.cita.domain.exception.CitaYaCompletadaException;

public class Cita {
    private final Long id;
    private final TipoCita tipo;
    private final String asunto;
    private final String descripcion;
    private final LocalDateTime fecha;
    private boolean completada;
    private final Long clienteId;
    private final String responsable; // email de quien va; null = sin asignar

    public Cita(Long id, TipoCita tipo, String asunto, String descripcion, LocalDateTime fecha,
            boolean completada, Long clienteId, String responsable) {
        this.id = id;
        this.tipo = tipo;
        this.asunto = asunto;
        this.descripcion = descripcion;
        this.fecha = fecha;
        this.completada = completada;
        this.clienteId = clienteId;
        this.responsable = responsable;
    }

    public static Cita nueva(TipoCita tipo, String asunto, String descripcion, LocalDateTime fecha,
            Long clienteId, String responsable) {
        if (tipo == null) {
            throw new IllegalArgumentException("El tipo de la cita es obligatorio");
        }

        if (asunto == null || asunto.isBlank()) {
            throw new IllegalArgumentException("El asunto de la cita es obligatorio");
        }

        if (fecha == null) {
            throw new IllegalArgumentException("La fecha de la cita es obligatoria");
        }
        if (clienteId == null) {
            throw new IllegalArgumentException("El cliente de la cita es obligatorio");
        }

        // en minúsculas, como se guardan los emails de los usuarios; vacío = sin asignar
        String quien = (responsable == null || responsable.isBlank()) ? null : responsable.trim().toLowerCase();

        return new Cita(null, tipo, asunto, descripcion, fecha, false, clienteId, quien);

    }

    // la misma cita con otros datos: pasa las mismas reglas que una nueva y conserva el id y si está hecha
    public Cita conDatos(TipoCita tipo, String asunto, String descripcion, LocalDateTime fecha, Long clienteId,
            String responsable) {
        Cita datos = nueva(tipo, asunto, descripcion, fecha, clienteId, responsable);
        return new Cita(id, datos.tipo, datos.asunto, datos.descripcion, datos.fecha, completada, datos.clienteId,
                datos.responsable);
    }

    public void completar() {
        if (completada) {
            throw new CitaYaCompletadaException(id);
        }
        completada = true;
    }

    public boolean estaVencida(LocalDateTime ahora) {
        return !completada && fecha.isBefore(ahora);
    }

    public Long getId() {
        return id;
    }

    public TipoCita getTipo() {
        return tipo;
    }

    public String getAsunto() {
        return asunto;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public boolean isCompletada() {
        return completada;
    }

    public Long getClienteId() {
        return clienteId;
    }

    public String getResponsable() {
        return responsable;
    }
}
