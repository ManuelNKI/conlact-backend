package com.conlact.conlact_backend.config;

import com.conlact.conlact_backend.email.EmailTransport;
import com.conlact.conlact_backend.email.GmailApiEmailTransport;
import com.conlact.conlact_backend.email.SmtpEmailTransport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import static org.assertj.core.api.Assertions.assertThat;

class EmailTransportConfigTest {
    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(EmailTransportConfig.class);

    @Test
    @DisplayName("Gmail API es el proveedor predeterminado y arranca sin credenciales con el correo apagado")
    void shouldSelectGmailByDefault() {
        runner.run(context -> {
            assertThat(context).hasSingleBean(EmailTransport.class);
            assertThat(context.getBean(EmailTransport.class)).isInstanceOf(GmailApiEmailTransport.class);
        });
    }

    @Test
    @DisplayName("Gmail API arranca con el remitente y las tres credenciales OAuth")
    void shouldStartWithGmailCredentials() {
        runner.withPropertyValues("app.mail.enabled=true", "app.mail.from=emisor@example.com",
                        "app.mail.gmail.client-id=cliente", "app.mail.gmail.client-secret=secreto",
                        "app.mail.gmail.refresh-token=token")
                .run(context -> assertThat(context).hasSingleBean(EmailTransport.class));
    }

    @Test
    @DisplayName("Gmail API informa de las variables requeridas cuando el correo está habilitado")
    void shouldRejectIncompleteGmailConfiguration() {
        runner.withPropertyValues("app.mail.enabled=true").run(context -> assertThat(context.getStartupFailure())
                .hasRootCauseMessage("Gmail API requiere MAIL_FROM, GMAIL_CLIENT_ID, "
                        + "GMAIL_CLIENT_SECRET y GMAIL_REFRESH_TOKEN cuando MAIL_ENABLED=true"));
    }

    @Test
    @DisplayName("SMTP se selecciona explícitamente y no requiere credenciales de Gmail API")
    void shouldSelectSmtpWhenConfigured() {
        runner.withBean(JavaMailSenderImpl.class)
                .withPropertyValues("app.mail.enabled=true", "app.mail.provider=smtp")
                .run(context -> {
                    assertThat(context).hasSingleBean(EmailTransport.class);
                    assertThat(context.getBean(EmailTransport.class)).isInstanceOf(SmtpEmailTransport.class);
                });
    }
}
