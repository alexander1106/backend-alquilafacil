package com.gaslac.arrendamientos.entity;

import java.math.BigDecimal;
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
import jakarta.persistence.UniqueConstraint;
import lombok.Data;

/**
 * Cobro mensual de la renta de un inquilino. Hay un solo pago por inquilino y
 * mes ("periodo" es siempre el día 1 del mes). Mientras está PENDIENTE no tiene
 * fecha ni método de pago; si pasó la fecha de vencimiento se considera vencido.
 * El SUPERADMIN ve todos; un ADMINISTRADOR (propietario) solo los de sus
 * propias propiedades.
 */
@Entity
@Table(
    name = "pagos",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_pago_inquilino_periodo",
        columnNames = {"inquilino_id", "periodo"}
    )
)
@Data
public class Pagos {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "inquilino_id", nullable = false)
    private Inquilinos inquilino;

    /** Mes que se cobra, siempre el día 1 (ej. 2026-11-01 = noviembre 2026). */
    @Column(nullable = false)
    private LocalDate periodo;

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal monto;

    @Column(name = "fecha_vencimiento", nullable = false)
    private LocalDate fechaVencimiento;

    /** Solo cuando estado = PAGADO. */
    @Column(name = "fecha_pago")
    private LocalDate fechaPago;

    /** Solo cuando estado = PAGADO. */
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private MetodoPago metodo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoPago estado = EstadoPago.PENDIENTE;

    @Column(length = 300)
    private String notas;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;


    public enum EstadoPago {

        PENDIENTE,
        PAGADO

    }


    public enum MetodoPago {

        EFECTIVO,
        TRANSFERENCIA,
        YAPE,
        PLIN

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
