package com.gaslac.arrendamientos.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.gaslac.arrendamientos.entity.Pagos.EstadoPago;
import com.gaslac.arrendamientos.entity.Pagos.MetodoPago;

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
 * Cobro mensual de la suscripción de un propietario a la plataforma. Hay uno
 * por propietario y mes ("periodo" es siempre el día 1). Solo lo gestiona el
 * SUPERADMIN. Es independiente de {@link Pagos}, que son las rentas que un
 * propietario cobra a sus inquilinos.
 */
@Entity
@Table(
    name = "pagos_plataforma",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_pago_plataforma_propietario_periodo",
        columnNames = {"propietario_id", "periodo"}
    )
)
@Data
public class PagosPlataforma {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "propietario_id", nullable = false)
    private Usuarios propietario;

    /** Mes que se cobra, siempre el día 1. */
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
