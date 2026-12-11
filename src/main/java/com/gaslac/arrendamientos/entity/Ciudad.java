package com.gaslac.arrendamientos.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Table(name = "ciudades")
@Data
public class Ciudad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String nombre;

    /** Departamento o región a la que pertenece (ej. San Martín). */
    @Column(length = 100)
    private String departamento;

    /** Nota o referencia libre (ej. zona universitaria, sector comercial). */
    @Column(length = 250)
    private String notas;

    @Column(nullable = false)
    private Boolean activo = true;

    /** Marca la ciudad como destacada en el catálogo. */
    @Column(nullable = false)
    private Boolean destacado = false;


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