package com.gaslac.arrendamientos.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Recordatorio de pago que ya salió; evita enviarlo dos veces. */
@Entity
@Table(name = "recordatorios_enviados")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RecordatoriosEnviados {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "pago_id", nullable = false)
    private Long pagoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Tipo tipo;

    @Column(nullable = false, length = 20)
    private String canal;

    @Column(name = "enviado_en", nullable = false)
    private LocalDateTime enviadoEn;


    public enum Tipo {
        ANTES,
        HOY,
        VENCIDO
    }
}
