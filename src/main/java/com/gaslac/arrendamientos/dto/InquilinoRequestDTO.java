package com.gaslac.arrendamientos.dto;

import lombok.Data;

@Data
public class InquilinoRequestDTO {

    private String nombre;

    /** 8 dígitos. */
    private String dni;

    private String telefono;

    /** Opcional. */
    private String email;

    /**
     * Opcional: si se envía, debe coincidir con la propiedad de la habitación.
     * Sirve solo para que el frontend filtre las habitaciones por propiedad.
     */
    private Long propiedadId;

    private Long habitacionId;

    /** Formato AAAA-MM-DD. */
    private String fechaIngreso;

    /** Día del mes en que paga, de 1 a 31. */
    private Integer diaPago;

    /**
     * Opcional. Si se envía, al registrar el inquilino también se genera su
     * contrato de arrendamiento en la misma operación (ver "Generar
     * Contrato de Arrendamiento" en el formulario). Se ignora al editar un
     * inquilino: los contratos se gestionan aparte en /api/contratos.
     */
    private ContratoRequestDTO contrato;

}
