package com.careerpilot.service;

import java.util.Base64;
import java.util.Map;
import java.time.Duration;
import java.io.ByteArrayOutputStream;
import jakarta.mail.Message;
import jakarta.mail.internet.InternetAddress;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class GmailOtpSender {
    private final JavaMailSender mail;
    private final String from;

    @Value("${OTP_TRANSPORT:smtp}") private String transport;
    @Value("${GMAIL_CLIENT_ID:}") private String clientId;
    @Value("${GMAIL_CLIENT_SECRET:}") private String clientSecret;
    @Value("${GMAIL_REFRESH_TOKEN:}") private String refreshToken;

    public GmailOtpSender(JavaMailSender mail, @Value("${spring.mail.username}") String from) {
        this.mail = mail;
        this.from = from;
    }

    public void send(String recipient, String code) {
        send(recipient,code,"sign-in");
    }

    public void send(String recipient, String code, String purpose) {
        if (from.isBlank())
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Email is not configured");
        var message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(recipient);
        message.setSubject("CareerPilot AI " + purpose + " code");
        message.setText( "Your CareerPilot AI " + purpose + " code is " + code
                + ". It expires in 5 minutes. Never share this code. If you did not request it, ignore this email.");
        try {
            if ("gmail-api".equals(transport)) {
                sendApi(message);
            } else if ("smtp".equals(transport)) {
                mail.send(message);
            } else {
                throw new IllegalArgumentException("Unknown mail transport");
            }
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Email delivery failed. Please wait a minute and retry.");
        }
    }

    private void sendApi(SimpleMailMessage message) throws Exception {
        if (clientId.isBlank() || clientSecret.isBlank() || refreshToken.isBlank())
            throw new IllegalStateException("Missing Google credentials");
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(10));
        deliver(RestClient.builder().requestFactory(factory).build(), message);
    }

    void deliver(RestClient client, SimpleMailMessage message) throws Exception {
        var mime = mail.createMimeMessage();
        mime.setFrom(new InternetAddress(from, true));
        mime.setRecipient(Message.RecipientType.TO, new InternetAddress(message.getTo()[0], true));
        mime.setSubject(message.getSubject(), "UTF-8");
        mime.setText(message.getText(), "UTF-8");
        var bytes = new ByteArrayOutputStream();
        mime.writeTo(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes.toByteArray());

        var form = new LinkedMultiValueMap<String, String>();
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        form.add("refresh_token", refreshToken);
        form.add("grant_type", "refresh_token");
        Map<?, ?> token = client.post().uri("https://oauth2.googleapis.com/token")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form)
                .retrieve().body(Map.class);
        if (token == null || !(token.get("access_token") instanceof String access) || access.isBlank())
            throw new IllegalStateException("Google authorization failed");
        var result = client.post().uri("https://gmail.googleapis.com/gmail/v1/users/me/messages/send")
                .headers(h -> h.setBearerAuth(access)).contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("raw", raw)).retrieve().toBodilessEntity();
        if (!result.getStatusCode().is2xxSuccessful()) throw new IllegalStateException("Gmail rejected message");
    }
}
