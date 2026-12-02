package com.conlact.conlact_backend.email;

public interface EmailTransport {
    void send(Message message);

    record Message(String from, String senderName, String recipient, String subject, String html) {
    }
}
