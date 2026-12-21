package com.gestioncomercial.gestion_comercial.proyecto.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;

// modelo de dominio: Java puro. Empresa y contacto solo por su id (sin @ManyToOne)
public class Proyecto {
    private final Long id;
    private String titulo;
    private BigDecimal presupuesto;
    private Fase fase;
    private LocalDate fechaEntrega;
    private Long empresaId;
    private Long contactoId; // opcional: puede ser null

    // reconstruir un proyecto que ya existe (lo usa el mapper)
    public Proyecto(Long id, String titulo, BigDecimal presupuesto, Fase fase, LocalDate fechaEntrega,
            Long empresaId, Long contactoId) {
        this.id = id;
        this.titulo = titulo;
        this.presupuesto = presupuesto;
        this.fase = fase;
        this.fechaEntrega = fechaEntrega;
        this.empresaId = empresaId;
        this.contactoId = contactoId;
    }

    // crear un proyecto nuevo: valida y, si no traen fase, empieza en IDEA
    public static Proyecto nuevo(String titulo, BigDecimal presupuesto, Fase fase, LocalDate fechaEntrega,
            Long empresaId, Long contactoId) {
        validar(titulo, presupuesto, empresaId);
        Fase faseInicial = fase != null ? fase : Fase.IDEA; // la primera fase
        return new Proyecto(null, titulo, presupuesto, faseInicial, fechaEntrega, empresaId, contactoId);
    }

    // cambiar los datos. Si no envían fase, se queda la que tenía
    public void actualizar(String titulo, BigDecimal presupuesto, Fase fase, LocalDate fechaEntrega,
            Long empresaId, Long contactoId) {
        validar(titulo, presupuesto, empresaId);
        this.titulo = titulo;
        this.presupuesto = presupuesto;
        if (fase != null) {
            this.fase = fase;
        }
        this.fechaEntrega = fechaEntrega;
        this.empresaId = empresaId;
        this.contactoId = contactoId;
    }

    // mover de fase sin tocar el resto
    public void cambiarFase(Fase nuevaFase) {
        if (nuevaFase == null) {
            throw new IllegalArgumentException("La fase es obligatoria");
        }
        this.fase = nuevaFase;
    }

    private static void validar(String titulo, BigDecimal presupuesto, Long empresaId) {
        if (titulo == null || titulo.isBlank()) {
            throw new IllegalArgumentException("El título del proyecto es obligatorio");
        }
        if (presupuesto == null) {
            throw new IllegalArgumentException("El presupuesto del proyecto es obligatorio");
        }
        if (presupuesto.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El presupuesto no puede ser negativo");
        }
        if (empresaId == null) {
            throw new IllegalArgumentException("La empresa del proyecto es obligatoria");
        }
    }

    public Long getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public BigDecimal getImporte() {
        return presupuesto;
    }

    public Fase getFase() {
        return fase;
    }

    public LocalDate getFechaEntrega() {
        return fechaEntrega;
    }

    public Long getEmpresaId() {
        return empresaId;
    }

    public Long getContactoId() {
        return contactoId;
    }
}
