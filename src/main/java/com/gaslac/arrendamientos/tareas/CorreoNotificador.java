package com.gaslac.arrendamientos.tareas;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/** Correo por SMTP. Está activo solo si se configura spring.mail.host (variable SPRING_MAIL_HOST). */
@Component
public class CorreoNotificador implements Notificador {

    private final ObjectProvider<JavaMailSender> sender;

    private final String remitente;

    private final String servidor;

    public CorreoNotificador(ObjectProvider<JavaMailSender> sender,
            @Value("${app.correo.remitente}") String remitente,
            @Value("${spring.mail.host:}") String servidor) {
        this.sender = sender;
        this.remitente = remitente;
        this.servidor = servidor;
    }

    @Override
    public String canal() {
        return "CORREO";
    }

    @Override
    public boolean puedeEnviar(Recordatorio r) {
        // Una variable definida pero vacía (como la deja docker compose) cuenta como no configurado.
        return !servidor.isBlank() && sender.getIfAvailable() != null
                && r.correo() != null && !r.correo().isBlank();
    }

    @Override
    public void enviar(Recordatorio r) {

        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setFrom(remitente);
        mensaje.setTo(r.correo());
        mensaje.setSubject(r.asunto());
        mensaje.setText(r.mensaje());

        sender.getObject().send(mensaje);
    }
}
