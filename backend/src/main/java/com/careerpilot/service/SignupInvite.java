package com.careerpilot.service;

import com.careerpilot.dto.AuthDtos;
import com.careerpilot.entity.AccountEntity;
import com.careerpilot.repository.AccountRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Locale;
import static org.springframework.http.HttpStatus.*;

@Service
public class SignupInvite {
    private final String address;
    private final AccountRepository accounts;
    private final AuthService auth;
    private final GmailOtpSender mail;
    private final PasswordEncoder encoder;
    private final SecureRandom random = new SecureRandom();
    private Instant nextSend = Instant.EPOCH;
    private static final String KEY = SignupInvite.class.getName();
    private record Pending(AccountEntity account, String digest, Instant expiry, int remaining) {}

    public SignupInvite(@Value("${SIGNUP_ALLOWED_EMAIL:}") String address, AccountRepository accounts,
                        AuthService auth, GmailOtpSender mail, PasswordEncoder encoder) {
        this.address = address.trim().toLowerCase(Locale.ROOT);
        this.accounts = accounts;
        this.auth = auth;
        this.mail = mail;
        this.encoder = encoder;
    }

    public boolean configured() { return !address.isEmpty(); }
    public boolean open() { return configured() && !accounts.existsByEmailIgnoreCase(address); }

    private synchronized void reserve() {
        if (Instant.now().isBefore(nextSend))
            throw new ResponseStatusException(TOO_MANY_REQUESTS, "Wait a minute before requesting another code.");
        nextSend = Instant.now().plusSeconds(60);
    }

    public void begin(AuthDtos.SignupRequest request, HttpSession session) {
        if (!address.equalsIgnoreCase(request.email().trim()) || !open())
            throw new ResponseStatusException(FORBIDDEN, "Registration is by invitation only.");
        reserve();
        var account = auth.prepare(request);
        String code = String.format(Locale.ROOT, "%06d", random.nextInt(1000000));
        var pending = new Pending(account, encoder.encode(code), Instant.now().plusSeconds(300), 5);
        session.removeAttribute(KEY);
        mail.send(address, code);
        session.setAttribute(KEY, pending);
    }

    public synchronized void finish(HttpSession session, String code) {
        var invalid = new ResponseStatusException(BAD_REQUEST, "Invalid or expired registration code.");
        if (!(session.getAttribute(KEY) instanceof Pending p)) throw invalid;
        session.removeAttribute(KEY);
        if (!p.expiry().isAfter(Instant.now()) || !address.equals(p.account().getEmail()) || !open()) throw invalid;
        if (!encoder.matches(code, p.digest())) {
            if (p.remaining() > 1)
                session.setAttribute(KEY, new Pending(p.account(), p.digest(), p.expiry(), p.remaining()-1));
            throw invalid;
        }
        accounts.saveAndFlush(p.account());
    }
}
