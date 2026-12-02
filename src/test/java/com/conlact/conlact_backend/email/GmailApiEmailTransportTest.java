package com.conlact.conlact_backend.email;

import com.jayway.jsonpath.JsonPath;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;

import java.io.ByteArrayInputStream;
import java.util.Base64;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GmailApiEmailTransportTest {
    private static final String TOKEN_URL = "https://oauth2.googleapis.com/token";
    private static final String SEND_URL = "https://gmail.googleapis.com/gmail/v1/users/me/messages/send";
    private static final EmailTransport.Message MESSAGE = new EmailTransport.Message(
            "emisor@example.com", "CONLAC-T", "cliente@example.com", "Información de Pilahuín",
            "<p>Hola, María</p>");

    private MockRestServiceServer server;
    private GmailApiEmailTransport transport;

    @BeforeEach
    void setUp() {
        var builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        transport = new GmailApiEmailTransport(builder.build(), "cliente", "secreto+&", "renovación+&");
    }

    @Test
    @DisplayName("Gmail API reutiliza el token OAuth y envía un mensaje MIME HTML en UTF-8")
    void shouldSendMimeMessageAndReuseAccessToken() {
        var form = new LinkedMultiValueMap<String, String>();
        form.add("client_id", "cliente");
        form.add("client_secret", "secreto+&");
        form.add("refresh_token", "renovación+&");
        form.add("grant_type", "refresh_token");
        server.expect(requestTo(TOKEN_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_FORM_URLENCODED))
                .andExpect(content().formData(form))
                .andRespond(withSuccess(tokenResponse("token-1"), MediaType.APPLICATION_JSON));
        server.expect(requestTo(SEND_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer token-1"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(request -> {
                    String json = ((MockClientHttpRequest) request).getBodyAsString();
                    String raw = JsonPath.read(json, "$.raw");
                    assertThat(raw).matches("[A-Za-z0-9_-]+");
                    byte[] bytes = Base64.getUrlDecoder().decode(raw);
                    try {
                        var mime = new MimeMessage(Session.getInstance(new Properties()), new ByteArrayInputStream(bytes));
                        var sender = (InternetAddress) mime.getFrom()[0];
                        assertThat(sender.getAddress()).isEqualTo(MESSAGE.from());
                        assertThat(sender.getPersonal()).isEqualTo(MESSAGE.senderName());
                        assertThat(mime.getAllRecipients()[0].toString()).isEqualTo(MESSAGE.recipient());
                        assertThat(mime.getSubject()).isEqualTo(MESSAGE.subject());
                        assertThat(mime.getContentType()).startsWith("text/html").containsIgnoringCase("charset=UTF-8");
                        assertThat(mime.getContent()).isEqualTo(MESSAGE.html());
                    } catch (Exception ex) {
                        throw new AssertionError("El mensaje debe ser MIME válido", ex);
                    }
                })
                .andRespond(withSuccess("{\"id\":\"123\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(SEND_URL))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer token-1"))
                .andRespond(withSuccess("{\"id\":\"124\"}", MediaType.APPLICATION_JSON));

        transport.send(MESSAGE);
        transport.send(MESSAGE);

        server.verify();
    }

    @Test
    @DisplayName("Gmail API renueva el token y reintenta una vez cuando Google responde 401")
    void shouldRefreshAfterUnauthorizedResponse() {
        expectAccessToken("token-vencido");
        server.expect(requestTo(SEND_URL))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer token-vencido"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));
        expectAccessToken("token-nuevo");
        server.expect(requestTo(SEND_URL))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer token-nuevo"))
                .andRespond(withSuccess("{\"id\":\"123\"}", MediaType.APPLICATION_JSON));

        transport.send(MESSAGE);

        server.verify();
    }

    @Test
    @DisplayName("Gmail API propaga el límite de envío sin repetir el envío ni exponer la respuesta de Google")
    void shouldPropagateSendErrorsWithoutExposingResponseBody() {
        expectAccessToken("token");
        server.expect(requestTo(SEND_URL))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).body("datos sensibles"));

        assertThatThrownBy(() -> transport.send(MESSAGE))
                .isInstanceOf(EmailDeliveryException.class)
                .hasMessageContaining("HTTP 429")
                .hasMessageNotContaining("datos sensibles")
                .hasNoCause();

        server.verify();
    }

    @Test
    @DisplayName("Gmail API detiene el envío cuando Google rechaza las credenciales OAuth")
    void shouldStopWhenGoogleRejectsOAuthCredentials() {
        server.expect(requestTo(TOKEN_URL))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST).body("{\"error\":\"invalid_grant\"}"));

        assertThatThrownBy(() -> transport.send(MESSAGE))
                .isInstanceOf(EmailDeliveryException.class)
                .hasMessageContaining("renovar el acceso OAuth de Gmail", "HTTP 400");

        server.verify();
    }

    private void expectAccessToken(String token) {
        server.expect(requestTo(TOKEN_URL))
                .andRespond(withSuccess(tokenResponse(token), MediaType.APPLICATION_JSON));
    }

    private static String tokenResponse(String token) {
        return """
                {"access_token":"%s","expires_in":3600,"token_type":"Bearer"}
                """.formatted(token);
    }
}
