package com.gaslac.arrendamientos.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Marca que el sistema ya generó el pago de un inquilino para un mes. */
@Entity
@Table(name = "cargos_generados")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CargosGenerados {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "inquilino_id", nullable = false)
    private Long inquilinoId;

    @Column(nullable = false)
    private LocalDate periodo;

    @Column(name = "generado_en", nullable = false)
    private LocalDateTime generadoEn;

}
