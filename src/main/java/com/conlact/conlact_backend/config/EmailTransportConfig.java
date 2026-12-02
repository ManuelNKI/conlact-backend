package com.conlact.conlact_backend.config;

import com.conlact.conlact_backend.email.EmailTransport;
import com.conlact.conlact_backend.email.GmailApiEmailTransport;
import com.conlact.conlact_backend.email.SmtpEmailTransport;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Locale;

@Configuration(proxyBeanMethods = false)
public class EmailTransportConfig {
    @Bean
    EmailTransport emailTransport(ObjectProvider<JavaMailSender> smtpSender,
                                  @Value("${app.mail.provider:gmail}") String provider,
                                  @Value("${app.mail.enabled:false}") boolean enabled,
                                  @Value("${app.mail.from:no-reply@conlact.local}") String sender,
                                  @Value("${app.mail.gmail.client-id:}") String clientId,
                                  @Value("${app.mail.gmail.client-secret:}") String clientSecret,
                                  @Value("${app.mail.gmail.refresh-token:}") String refreshToken) {
        return switch (provider.trim().toLowerCase(Locale.ROOT)) {
            case "gmail" -> {
                if (enabled && (clientId.isBlank() || clientSecret.isBlank() || refreshToken.isBlank()
                        || sender.isBlank() || sender.equalsIgnoreCase("no-reply@conlact.local"))) {
                    throw new IllegalStateException("Gmail API requiere MAIL_FROM, GMAIL_CLIENT_ID, "
                            + "GMAIL_CLIENT_SECRET y GMAIL_REFRESH_TOKEN cuando MAIL_ENABLED=true");
                }
                var requestFactory = new SimpleClientHttpRequestFactory();
                requestFactory.setConnectTimeout(Duration.ofSeconds(5));
                requestFactory.setReadTimeout(Duration.ofSeconds(5));
                RestClient http = RestClient.builder().requestFactory(requestFactory).build();
                yield new GmailApiEmailTransport(http, clientId, clientSecret, refreshToken);
            }
            case "smtp" -> new SmtpEmailTransport(smtpSender.getObject());
            default -> throw new IllegalArgumentException("MAIL_PROVIDER debe ser gmail o smtp");
        };
    }
}
