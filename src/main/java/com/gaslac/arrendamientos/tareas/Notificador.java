package com.gaslac.arrendamientos.tareas;

/** Un canal de envío (correo hoy; WhatsApp u otro se añaden implementando esta interfaz). */
public interface Notificador {

    String canal();

    /** false si el canal no está configurado o al destinatario le falta el dato necesario. */
    boolean puedeEnviar(Recordatorio recordatorio);

    /** Envía o lanza una excepción; solo se registra como enviado si no lanza nada. */
    void enviar(Recordatorio recordatorio);

}
