package com.sazondebarrio.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Component
@ConditionalOnProperty(name = "sazon.mail.habilitado", havingValue = "true")
public class CorreoReservas {
    private static final Logger LOG = LoggerFactory.getLogger(CorreoReservas.class);
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final JavaMailSender correo;
    private final String remitente;

    public CorreoReservas(JavaMailSender correo, @Value("${sazon.mail.remitente}") String remitente) {
        if (remitente.isBlank()) {
            throw new IllegalStateException("Configura SAZON_MAIL_FROM para habilitar los avisos de reservas.");
        }
        this.correo = correo;
        this.remitente = remitente;
    }

    @Async
    @TransactionalEventListener
    public void notificar(CambioReserva cambio) {
        String mensaje = switch (cambio.estado()) {
            case PENDIENTE -> "Recibimos tu solicitud. Está pendiente de confirmación.";
            case CONFIRMADA -> "Tu reserva está confirmada.";
            case CANCELADA -> "Tu reserva fue cancelada.";
            case FINALIZADA -> "Tu reserva ha finalizado.";
        };
        String codigo = String.format(Locale.ROOT, "RES-%04d", cambio.id());
        SimpleMailMessage aviso = new SimpleMailMessage();
        aviso.setFrom(remitente);
        aviso.setTo(cambio.destinatario());
        aviso.setSubject("Sazón de Barrio | " + codigo);
        aviso.setText("""
                %s

                Código de reserva: %s
                Fecha: %s
                Hora en Lima: %s

                Sazón de Barrio
                """.formatted(mensaje, codigo, cambio.fecha().format(FECHA), cambio.hora().format(HORA)));
        try {
            correo.send(aviso);
        } catch (MailException e) {
            LOG.warn("No se pudo enviar el aviso de la reserva {}. Tipo de error: {}.",
                    cambio.id(), e.getClass().getSimpleName());
        }
    }
}
