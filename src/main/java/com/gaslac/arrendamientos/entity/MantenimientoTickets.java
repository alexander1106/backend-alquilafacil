package com.gaslac.arrendamientos.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Data;

/**
 * Ticket de mantenimiento de una habitación. El SUPERADMIN ve todos; un
 * ADMINISTRADOR (propietario) solo los de sus propias propiedades.
 */
@Entity
@Table(name = "mantenimiento_tickets")
@Data
public class MantenimientoTickets {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "propiedad_id", nullable = false)
    private Propiedades propiedad;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "habitacion_id", nullable = false)
    private Habitaciones habitacion;

    /** Descripción corta del problema, ej. "Fuga en lavamanos". */
    @Column(nullable = false, length = 200)
    private String problema;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Prioridad prioridad = Prioridad.MEDIA;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoTicket estado = EstadoTicket.ABIERTO;

    /** Notas adicionales o instrucciones para el técnico. Opcional. */
    @Column(length = 1000)
    private String detalles;

    @Column(name = "resuelto_en")
    private LocalDateTime resueltoEn;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;


    public enum Prioridad {

        BAJA,
        MEDIA,
        ALTA,
        URGENTE

    }


    public enum EstadoTicket {

        ABIERTO,
        EN_PROCESO,
        RESUELTO,
        CANCELADO

    }


    @PrePersist
    public void prePersist() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
