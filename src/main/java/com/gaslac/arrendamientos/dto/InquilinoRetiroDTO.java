package com.gaslac.arrendamientos.dto;

import lombok.Data;

@Data
public class InquilinoRetiroDTO {

    /** Opcional, formato AAAA-MM-DD. Si se omite se usa la fecha de hoy. */
    private String fechaSalida;

}
