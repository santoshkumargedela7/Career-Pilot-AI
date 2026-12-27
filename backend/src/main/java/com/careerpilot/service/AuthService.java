package com.careerpilot.service;

import com.careerpilot.dto.AuthDtos;
import com.careerpilot.entity.AccountEntity;
import com.careerpilot.entity.PasswordOtpEntity;
import com.careerpilot.repository.AccountRepository;
import com.careerpilot.repository.PasswordOtpRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mail.MailException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class AuthService {
    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private final AccountRepository accounts;
    private final PasswordOtpRepository otps;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;
    private final RestClient restClient = RestClient.builder()
            .baseUrl("https://api.resend.com")
            .build();
    private final SecureRandom random = new SecureRandom();
    private final int expiryMinutes;
    private final String mailProvider;
    private final String resendApiKey;
    private final String resendFrom;

    public AuthService(AccountRepository accounts, PasswordOtpRepository otps,
                       PasswordEncoder passwordEncoder, JavaMailSender mailSender,
                       @Value("${careerpilot.auth.otp-expiry-minutes:10}") int expiryMinutes,
                       @Value("${careerpilot.mail.provider:smtp}") String mailProvider,
                       @Value("${RESEND_API_KEY:}") String resendApiKey,
                       @Value("${RESEND_FROM:}") String resendFrom) {
        this.accounts = accounts;
        this.otps = otps;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
        this.expiryMinutes = expiryMinutes;
        this.mailProvider = mailProvider;
        this.resendApiKey = resendApiKey;
        this.resendFrom = resendFrom;
    }

    @Transactional
    public void requestSignup(AuthDtos.SignupRequest request) {
        String username = request.username().trim();
        String email = request.email().trim().toLowerCase();
        if (accounts.existsByUsernameIgnoreCase(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already in use");
        }
        if (accounts.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already in use");
        }

        AccountEntity pending = new AccountEntity();
        pending.setUsername(username);
        pending.setEmail(email);
        pending.setPasswordHash(passwordEncoder.encode(request.password()));
        pending.setEnabled(false);
        accounts.save(pending);
        sendOtp(email, "SIGNUP");
    }

    @Transactional
    public void verifySignup(AuthDtos.VerifyOtpRequest request) {
        verifyOtp(request.email(), "SIGNUP", request.otp());
        AccountEntity account = accounts.findByEmailIgnoreCase(request.email().trim().toLowerCase())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Signup was not found"));
        if (account.isEnabled()) return;
        account.setEnabled(true);
        accounts.save(account);
    }

    @Transactional
    public void requestPasswordReset(AuthDtos.OtpRequest request) {
        String email = request.email().trim().toLowerCase();
        if (accounts.findByEmailIgnoreCase(email).isPresent()) {
            sendOtp(email, "RESET");
        }
    }

    @Transactional
    public void resetPassword(AuthDtos.ResetPasswordRequest request) {
        verifyOtp(request.email(), "RESET", request.otp());
        String email = request.email().trim().toLowerCase();
        AccountEntity account = accounts.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Account not found"));
        account.setPasswordHash(passwordEncoder.encode(request.password()));
        accounts.save(account);
    }

    private void sendOtp(String email, String purpose) {
        otps.deleteByEmailIgnoreCaseAndPurpose(email, purpose);
        String otp = String.format("%06d", random.nextInt(1_000_000));

        PasswordOtpEntity entity = new PasswordOtpEntity();
        entity.setEmail(email);
        entity.setPurpose(purpose);
        entity.setCodeHash(hash(otp));
        entity.setExpiresAt(Instant.now().plusSeconds(expiryMinutes * 60L));
        entity.setUsed(false);
        entity.setAttempts(0);
        otps.save(entity);

        String subject = "CareerPilot verification code";
        String text = "Your CareerPilot verification code is " + otp
                + ". It expires in " + expiryMinutes + " minutes.";
        if ("resend".equalsIgnoreCase(mailProvider)) {
            if (resendApiKey.isBlank() || resendFrom.isBlank()) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "OTP email is not configured. Set RESEND_API_KEY and RESEND_FROM.");
            }
            try {
                restClient.post()
                        .uri("/emails")
                        .header("Authorization", "Bearer " + resendApiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of("from", resendFrom, "to", List.of(email),
                                "subject", subject, "text", text))
                        .retrieve()
                        .toBodilessEntity();
            } catch (RestClientException ex) {
                log.warn("OTP delivery through Resend failed: {}", ex.getMessage());
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "OTP email could not be sent. Check the Resend API key and verified sender.", ex);
            }
        } else if ("smtp".equalsIgnoreCase(mailProvider)) {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(email);
            message.setSubject(subject);
            message.setText(text);
            try {
                mailSender.send(message);
            } catch (MailException ex) {
                log.warn("OTP delivery through SMTP failed: {}", ex.getMessage());
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "OTP email could not be sent. Check the SMTP settings and network access.", ex);
            }
        } else {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Unsupported OTP_MAIL_PROVIDER: " + mailProvider);
        }
    }

    private void verifyOtp(String email, String purpose, String otp) {
        String normalizedEmail = email.trim().toLowerCase();
        PasswordOtpEntity entity = otps.findTopByEmailIgnoreCaseAndPurposeAndUsedFalseOrderByCreatedAtDesc(
                        normalizedEmail, purpose)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "OTP is invalid or expired"));
        if (Instant.now().isAfter(entity.getExpiresAt())) {
            entity.setUsed(true);
            otps.save(entity);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "OTP is invalid or expired");
        }
        if (entity.getAttempts() >= 5) {
            entity.setUsed(true);
            otps.save(entity);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Too many OTP attempts");
        }
        if (!MessageDigest.isEqual(entity.getCodeHash().getBytes(StandardCharsets.UTF_8),
                hash(otp).getBytes(StandardCharsets.UTF_8))) {
            entity.setAttempts(entity.getAttempts() + 1);
            otps.save(entity);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "OTP is invalid");
        }
        entity.setUsed(true);
        otps.save(entity);
    }

    private String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder();
            for (byte part : digest) result.append(String.format("%02x", part));
            return result.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("Cannot hash OTP", ex);
        }
    }
}
