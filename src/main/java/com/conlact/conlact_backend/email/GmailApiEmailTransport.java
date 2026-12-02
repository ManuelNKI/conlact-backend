package com.conlact.conlact_backend.email;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Properties;

public class GmailApiEmailTransport implements EmailTransport {
    private static final String TOKEN_URL = "https://oauth2.googleapis.com/token";
    private static final String SEND_URL = "https://gmail.googleapis.com/gmail/v1/users/me/messages/send";
    private static final Session MIME_SESSION = Session.getInstance(new Properties());

    private final RestClient http;
    private final String clientId;
    private final String clientSecret;
    private final String refreshToken;
    private AccessToken cachedToken;

    public GmailApiEmailTransport(RestClient http, String clientId, String clientSecret, String refreshToken) {
        this.http = http;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.refreshToken = refreshToken;
    }

    @Override
    public void send(Message message) {
        String rawMessage = encodeMessage(message);
        AccessToken token = getAccessToken(null);
        try {
            sendRawMessage(rawMessage, token);
        } catch (HttpClientErrorException.Unauthorized ex) {
            // Una respuesta 401 rechaza el envío antes de aceptar el mensaje.
            sendRawMessageWithRefreshedToken(rawMessage, token);
        } catch (RestClientException ex) {
            throw requestFailure("enviar el correo con Gmail API", ex);
        }
    }

    private void sendRawMessageWithRefreshedToken(String rawMessage, AccessToken rejectedToken) {
        AccessToken refreshedToken = getAccessToken(rejectedToken);
        try {
            sendRawMessage(rawMessage, refreshedToken);
        } catch (RestClientException ex) {
            throw requestFailure("enviar el correo con Gmail API", ex);
        }
    }

    private void sendRawMessage(String rawMessage, AccessToken token) {
        var response = http.post().uri(SEND_URL)
                .headers(headers -> headers.setBearerAuth(token.value()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("raw", rawMessage))
                .retrieve()
                .toBodilessEntity();
        if (!response.getStatusCode().is2xxSuccessful()) {
            throw new EmailDeliveryException("Respuesta inesperada de Gmail API (HTTP "
                    + response.getStatusCode().value() + ")");
        }
    }

    private synchronized AccessToken getAccessToken(AccessToken rejectedToken) {
        Instant now = Instant.now();
        if (cachedToken != null && cachedToken != rejectedToken && now.isBefore(cachedToken.refreshAt())) {
            return cachedToken;
        }

        cachedToken = null;
        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("client_id", clientId);
        body.add("client_secret", clientSecret);
        body.add("refresh_token", refreshToken);
        body.add("grant_type", "refresh_token");

        TokenResponse response;
        try {
            response = http.post().uri(TOKEN_URL)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(body)
                    .retrieve()
                    .body(TokenResponse.class);
        } catch (RestClientException ex) {
            throw requestFailure("renovar el acceso OAuth de Gmail", ex);
        }

        if (response == null || response.accessToken() == null || response.accessToken().isBlank()
                || response.expiresIn() <= 0) {
            throw new EmailDeliveryException("Google devolvió un token de acceso incompleto");
        }
        long refreshMargin = Math.min(60, response.expiresIn() / 2);
        cachedToken = new AccessToken(response.accessToken(), now.plusSeconds(response.expiresIn() - refreshMargin));
        return cachedToken;
    }

    private static String encodeMessage(Message message) {
        try {
            MimeMessage mimeMessage = new MimeMessage(MIME_SESSION);
            MimeEmail.populate(mimeMessage, message);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            mimeMessage.writeTo(bytes);
            return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes.toByteArray());
        } catch (MessagingException | IOException ex) {
            throw new EmailDeliveryException("No se pudo preparar el correo para Gmail API", ex);
        }
    }

    private static EmailDeliveryException requestFailure(String operation, RestClientException error) {
        // Los errores HTTP pueden incluir datos sensibles en el cuerpo de la respuesta.
        if (error instanceof RestClientResponseException responseError) {
            return new EmailDeliveryException("No se pudo " + operation + " (HTTP "
                    + responseError.getStatusCode().value() + ")");
        }
        return new EmailDeliveryException("No se pudo " + operation + " por un error de comunicación con Google");
    }

    private record AccessToken(String value, Instant refreshAt) {
    }

    private record TokenResponse(@JsonProperty("access_token") String accessToken,
                                 @JsonProperty("expires_in") long expiresIn) {
    }
}
