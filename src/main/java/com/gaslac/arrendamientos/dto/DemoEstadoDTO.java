package com.gaslac.arrendamientos.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Estado de la cuenta demo, para el panel del SUPERADMIN. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DemoEstadoDTO {

    /** app.demo.enabled: si el botón "Demo Directa" funciona. */
    private boolean habilitada;

    private String usuario;

    /** Si la cuenta demo existe en la base de datos. */
    private boolean creada;

}
