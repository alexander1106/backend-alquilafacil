package com.gaslac.arrendamientos.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class LoginResponseDTO {

    private String token;

    private String tipo;

    private String usuario;

    private String rol;

    private long expiraEnMs;

    /** Resumen de la cuenta y sus límites (ver CuentaDTO). */
    private CuentaDTO cuenta;

}
