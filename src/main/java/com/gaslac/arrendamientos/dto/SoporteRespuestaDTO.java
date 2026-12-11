package com.gaslac.arrendamientos.dto;

import lombok.Data;

/** Lo que el SUPERADMIN envía al atender un ticket. Los campos omitidos no cambian. */
@Data
public class SoporteRespuestaDTO {

    /** Opcional. */
    private String respuesta;

    /** Opcional: ABIERTO o RESUELTO. */
    private String estado;

}
