package com.gaslac.arrendamientos.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CiudadConteoDTO {

    private Long id;

    private String nombre;

    private long cantidad;

}
