package com.gaslac.arrendamientos.tareas;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import com.gaslac.arrendamientos.entity.RecordatoriosEnviados.Tipo;

/** Datos de un aviso de cobro, ya separados de la base para poder enviarlo sin transacción abierta. */
public record Recordatorio(
        Long pagoId,
        Tipo tipo,
        String inquilinoNombre,
        String correo,
        String telefono,
        String propietarioNombre,
        String propiedadNombre,
        String habitacionNumero,
        BigDecimal monto,
        LocalDate fechaVencimiento
) {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public String asunto() {
        return switch (tipo) {
            case ANTES -> "Tu renta está por vencer";
            case HOY -> "Tu renta vence hoy";
            case VENCIDO -> "Tienes un pago de renta vencido";
        };
    }

    public String mensaje() {
        return "Hola " + inquilinoNombre + ",\n\n" + asunto() + ": S/ " + monto
                + " (habitación " + habitacionNumero + ", " + propiedadNombre + "), con vencimiento el "
                + FECHA.format(fechaVencimiento)
                + ".\n\nSi ya pagaste, puedes ignorar este mensaje.\n\n" + propietarioNombre;
    }
}
