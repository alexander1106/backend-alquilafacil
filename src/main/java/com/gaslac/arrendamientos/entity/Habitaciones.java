package com.gaslac.arrendamientos.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Data;

/**
 * Habitación (cuarto) de una propiedad. El número es único dentro de cada
 * propiedad. La primera foto de la lista es la portada.
 */
@Entity
@Table(
    name = "habitaciones",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_habitacion_propiedad_numero",
        columnNames = {"propiedad_id", "numero"}
    )
)
@Data
public class Habitaciones {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "propiedad_id", nullable = false)
    private Propiedades propiedad;

    /** Identificador visible de la habitación, ej. "101" o "A-1". */
    @Column(nullable = false, length = 30)
    private String numero;

    /** Tipo de habitación, ej. "Individual". Las opciones las define el frontend. */
    @Column(nullable = false, length = 50)
    private String tipo;

    @Column(nullable = false)
    private Integer piso;

    @Column(name = "precio_mensual", nullable = false, precision = 8, scale = 2)
    private BigDecimal precioMensual;

    @Column(precision = 8, scale = 2)
    private BigDecimal garantia;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoHabitacion estado = EstadoHabitacion.DISPONIBLE;

    /** WhatsApp de contacto para los interesados en esta habitación. */
    @Column(name = "telefono_contacto", length = 20)
    private String telefonoContacto;

    @Column(length = 1000)
    private String descripcion;

    /** URLs de las fotos, en orden. La posición 0 es la portada. */
    @ElementCollection
    @CollectionTable(name = "habitacion_fotos", joinColumns = @JoinColumn(name = "habitacion_id"))
    @OrderColumn(name = "orden")
    @Column(name = "url", length = 500)
    private List<String> fotos = new ArrayList<>();

    /** Servicios y características, ej. "Baño Propio", "WiFi Alta Velocidad". */
    @ElementCollection
    @CollectionTable(name = "habitacion_servicios", joinColumns = @JoinColumn(name = "habitacion_id"))
    @OrderColumn(name = "orden")
    @Column(name = "servicio", length = 60)
    private List<String> servicios = new ArrayList<>();

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;


    public enum EstadoHabitacion {

        DISPONIBLE,
        OCUPADA,
        RESERVADA,
        MANTENIMIENTO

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
