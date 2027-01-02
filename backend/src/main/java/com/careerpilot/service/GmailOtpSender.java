package com.careerpilot.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class GmailOtpSender {
    private final JavaMailSender mail;
    private final String from;

    public GmailOtpSender(JavaMailSender mail, @Value("${spring.mail.username}") String from) {
        this.mail = mail;
        this.from = from;
    }

    public void send(String recipient, String code) {
        if (from.isBlank())
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Email is not configured");
        var message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(recipient);
        message.setSubject("CareerPilot AI verification code");
        message.setText("Your CareerPilot AI code is " + code
                + ". It expires in 5 minutes. Never share this code. If you did not request it, ignore this email.");
        try {
            mail.send(message);
        } catch (MailException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Email delivery failed. Please wait a minute and retry.");
        }
    }
}
