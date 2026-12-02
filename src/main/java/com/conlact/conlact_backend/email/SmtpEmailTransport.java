package com.conlact.conlact_backend.email;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.io.UnsupportedEncodingException;

public class SmtpEmailTransport implements EmailTransport {
    private final JavaMailSender mailSender;

    public SmtpEmailTransport(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public void send(Message message) {
        MimeMessage mimeMessage = mailSender.createMimeMessage();
        try {
            MimeEmail.populate(mimeMessage, message);
        } catch (MessagingException | UnsupportedEncodingException ex) {
            throw new EmailDeliveryException("No se pudo preparar el correo", ex);
        }
        mailSender.send(mimeMessage);
    }
}
