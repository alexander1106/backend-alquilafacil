package com.gaslac.arrendamientos.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.hibernate.annotations.ColumnDefault;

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
 * Contrato de arrendamiento de un inquilino sobre una habitación. Se genera
 * normalmente al registrar al inquilino, con las cláusulas legales estándar
 * para Perú ya preseleccionadas. "habitacion" es una foto del cuarto en el
 * momento de la firma: si el inquilino cambia de habitación después, el
 * contrato anterior conserva la habitación con la que se firmó.
 */
@Entity
@Table(name = "contratos")
@Data
public class Contratos {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "inquilino_id", nullable = false)
    private Inquilinos inquilino;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "habitacion_id", nullable = false)
    private Habitaciones habitacion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Plazo plazo;

    @Column(name = "fecha_inicio", nullable = false)
    private LocalDate fechaInicio;

    @Column(name = "fecha_fin", nullable = false)
    private LocalDate fechaFin;

    /** Merced conductiva / renta mensual pactada en el contrato. */
    @Column(name = "renta_mensual", nullable = false, precision = 8, scale = 2)
    private BigDecimal rentaMensual;

    @ColumnDefault("0")
    @Column(name = "deposito_garantia", nullable = false, precision = 8, scale = 2)
    private BigDecimal depositoGarantia = BigDecimal.ZERO;

    /** Cláusula de Allanamiento a Futuro (Ley N° 30933 / Art. 594 CPC). */
    @ColumnDefault("true")
    @Column(name = "clausula_allanamiento_futuro", nullable = false)
    private Boolean clausulaAllanamientoFuturo = true;

    /** Servicios básicos incluidos (luz, agua potable e internet WiFi). */
    @ColumnDefault("true")
    @Column(name = "clausula_servicios_basicos", nullable = false)
    private Boolean clausulaServiciosBasicos = true;

    /** Prohibición expresa de subarrendamiento. */
    @ColumnDefault("true")
    @Column(name = "clausula_prohibicion_subarriendo", nullable = false)
    private Boolean clausulaProhibicionSubarriendo = true;

    /** Normas de convivencia y silencio nocturno (10:00 PM). */
    @ColumnDefault("true")
    @Column(name = "clausula_normas_convivencia", nullable = false)
    private Boolean clausulaNormasConvivencia = true;

    @Column(name = "condiciones_adicionales", length = 1000)
    private String condicionesAdicionales;

    @Enumerated(EnumType.STRING)
    @ColumnDefault("'ACTIVO'")
    @Column(nullable = false, length = 20)
    private EstadoContrato estado = EstadoContrato.ACTIVO;

    /** Fecha real de término (al finalizar o rescindir). null mientras está ACTIVO. */
    @Column(name = "fecha_finalizacion")
    private LocalDate fechaFinalizacion;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;


    public enum Plazo {

        TRES_MESES,
        SEIS_MESES,
        UN_ANIO,
        PERSONALIZADO

    }


    public enum EstadoContrato {

        ACTIVO,
        FINALIZADO,
        RESCINDIDO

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
