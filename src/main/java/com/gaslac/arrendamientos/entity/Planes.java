package com.gaslac.arrendamientos.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.ColumnDefault;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "planes")
@Data
public class Planes {

    /** Valor que significa "ilimitadas" en propiedadesLimite y cuartosLimite. */
    public static final int ILIMITADO = 999;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String nombre;

    @Column(name = "precio_mensual", nullable = false, precision = 8, scale = 2)
    private BigDecimal precioMensual;

    /**
     * Límite de habitaciones que permite el plan. Por convención de negocio,
     * 999 representa "ilimitadas".
     */
    @Column(name = "cuartos_limite", nullable = false)
    private Integer cuartosLimite;

    /**
     * Límite de propiedades que permite el plan. Igual que en las
     * habitaciones, 999 representa "ilimitadas". Los planes creados antes de
     * existir este campo quedan en 999 (sin cambio de comportamiento) hasta
     * que se editen.
     */
    @ColumnDefault("999")
    @Column(name = "propiedades_limite", nullable = false)
    private Integer propiedadesLimite;

    @Column(length = 300)
    private String descripcion;

    @Column(nullable = false)
    private Boolean destacado = false;

    @ElementCollection
    @CollectionTable(name = "plan_beneficios", joinColumns = @JoinColumn(name = "plan_id"))
    @OrderColumn(name = "orden")
    @Column(name = "beneficio", length = 200)
    private List<String> beneficios = new ArrayList<>();

    @Column(nullable = false)
    private Boolean activo = true;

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
