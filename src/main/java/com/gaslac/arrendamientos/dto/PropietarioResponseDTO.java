package com.gaslac.arrendamientos.dto;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Solo lo consume /api/propietarios, exclusivo de SUPERADMIN. Incluye la
 * contraseña ya descifrada para que la vea/copie desde el panel; nunca se
 * expone el hash bcrypt ni la copia cifrada de la entidad.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PropietarioResponseDTO {

    private Long id;

    private String nombre;

    private String usuario;

    private String email;

    private String telefono;

    private Long ciudadId;

    private String ciudadNombre;

    private Long planId;

    private String planNombre;

    private String estadoCuenta;

    private String estadoPagoPlan;

    private LocalDateTime fechaRegistro;

}
