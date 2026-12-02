package com.conlact.conlact_backend.email;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.MimeMessageHelper;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;

final class MimeEmail {
    private MimeEmail() {
    }

    static void populate(MimeMessage mimeMessage, EmailTransport.Message message)
            throws MessagingException, UnsupportedEncodingException {
        MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, StandardCharsets.UTF_8.name());
        helper.setFrom(message.from(), message.senderName());
        helper.setTo(message.recipient());
        helper.setSubject(message.subject());
        helper.setText(message.html(), true);
    }
}
