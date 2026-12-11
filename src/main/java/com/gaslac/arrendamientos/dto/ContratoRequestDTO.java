package com.gaslac.arrendamientos.dto;

import java.math.BigDecimal;

import lombok.Data;

@Data
public class ContratoRequestDTO {

    /**
     * Obligatorio solo para POST /api/contratos (crear un contrato suelto
     * para un inquilino existente, ej. una renovación). Cuando el contrato
     * se genera junto con el inquilino (anidado en InquilinoRequestDTO) se
     * ignora: el inquilino recién creado es el dueño del contrato.
     */
    private Long inquilinoId;

    /** TRES_MESES, SEIS_MESES, UN_ANIO o PERSONALIZADO. */
    private String plazo;

    /** Formato AAAA-MM-DD. */
    private String fechaInicio;

    /** Formato AAAA-MM-DD. Obligatorio solo si plazo = PERSONALIZADO; en los demás casos se calcula. */
    private String fechaFin;

    /** Merced conductiva / renta mensual. Si se omite, se usa el precio actual de la habitación. */
    private BigDecimal rentaMensual;

    /** Opcional; 0 si no aplica. */
    private BigDecimal depositoGarantia;

    /** Cláusulas legales; si se omiten, quedan activadas (true) por defecto. */
    private Boolean clausulaAllanamientoFuturo;

    private Boolean clausulaServiciosBasicos;

    private Boolean clausulaProhibicionSubarriendo;

    private Boolean clausulaNormasConvivencia;

    /** Opcional, máx. 1000 caracteres. */
    private String condicionesAdicionales;

    /**
     * Solo se usa al editar (PUT /api/contratos/{id}): ACTIVO, FINALIZADO o
     * RESCINDIDO. Al crear siempre queda en ACTIVO.
     */
    private String estado;

}
