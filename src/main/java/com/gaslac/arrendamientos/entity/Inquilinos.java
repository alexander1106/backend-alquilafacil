package com.gaslac.arrendamientos.entity;

import java.time.LocalDate;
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
 * Inquilino de una habitación. Mientras está ACTIVO ocupa la habitación;
 * al retirarlo queda como RETIRADO (historial) y la habitación se libera.
 * La propiedad se obtiene a través de la habitación.
 */
@Entity
@Table(name = "inquilinos")
@Data
public class Inquilinos {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "habitacion_id", nullable = false)
    private Habitaciones habitacion;

    @Column(nullable = false, length = 150)
    private String nombre;

    /** Documento de identidad: DNI (8 dígitos) o Carné de Extranjería (alfanumérico, hasta 12). */
    @Column(nullable = false, length = 12)
    private String dni;

    @Column(nullable = false, length = 20)
    private String telefono;

    @Column(length = 150)
    private String email;

    @Column(name = "fecha_ingreso", nullable = false)
    private LocalDate fechaIngreso;

    /** Día del mes (1 a 31) en que debe pagar. */
    @Column(name = "dia_pago", nullable = false)
    private Integer diaPago;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoInquilino estado = EstadoInquilino.ACTIVO;

    @Column(name = "fecha_salida")
    private LocalDate fechaSalida;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;


    public enum EstadoInquilino {

        ACTIVO,
        RETIRADO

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
