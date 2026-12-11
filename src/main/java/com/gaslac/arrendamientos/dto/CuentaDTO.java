package com.gaslac.arrendamientos.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Resumen de la cuenta autenticada y de sus límites. Se devuelve en el login
 * y en GET /api/auth/me. Los campos de límites solo se llenan para el rol
 * ADMINISTRADOR (propietario); en el SUPERADMIN quedan null.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CuentaDTO {

    private Long id;

    private String usuario;

    private String nombre;

    private String rol;

    private String email;

    private String telefono;

    /** Ciudad del propietario; null en el SUPERADMIN. */
    private String ciudadNombre;

    private Long planId;

    private String planNombre;

    /**
     * Máximo de propiedades que puede registrar, según su plan.
     * null = sin límite (plan en 999).
     */
    private Integer propiedadesPermitidas;

    /** Límite de propiedades del plan tal cual está configurado. 999 = ilimitadas. */
    private Integer propiedadesLimitePlan;

    /** Propiedades que tiene registradas ahora mismo. */
    private Long propiedadesActuales;

    /** Cuántas más puede registrar. null = sin límite. */
    private Integer propiedadesDisponibles;

    /** true si todavía puede registrar otra propiedad. */
    private Boolean puedeAgregarPropiedad;

    /** Límite de cuartos del plan tal cual está configurado. 999 = ilimitados. */
    private Integer cuartosPermitidos;

    /** Habitaciones que tiene registradas ahora mismo (todas sus propiedades). */
    private Long cuartosActuales;

    /** Cuántas habitaciones más puede registrar. null = sin límite. */
    private Integer cuartosDisponibles;

    /** true si todavía puede registrar otra habitación. */
    private Boolean puedeAgregarHabitacion;

    private String estadoPagoPlan;

}
