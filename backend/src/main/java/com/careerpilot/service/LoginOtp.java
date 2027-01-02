package com.careerpilot.service;

import com.careerpilot.repository.AccountRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import java.security.SecureRandom;
import org.springframework.security.core.Authentication;
import java.util.Locale;
import java.util.UUID;

import static org.springframework.http.HttpStatus.*;

@Service
public class LoginOtp {
    private static final String KEY = LoginOtp.class.getName();
    private final SecureRandom random = new SecureRandom();
    private final JdbcTemplate db;
    private final TransactionTemplate tx;
    private final PasswordEncoder encoder;
    private final GmailOtpSender sender;
    private final AccountRepository accounts;

    public LoginOtp(JdbcTemplate db, TransactionTemplate tx, PasswordEncoder encoder,
                    GmailOtpSender sender, AccountRepository accounts) {
        this.db = db;
        this.tx = tx;
        this.encoder = encoder;
        this.sender = sender;
        this.accounts = accounts;
    }

    private record Pending(UUID challenge, UUID salt, Authentication authentication, String passwordHash) {}

    public void begin(Authentication authentication, HttpSession session) {
        String name = authentication.getName();
        var user = accounts.findByUsernameIgnoreCase(name).filter(a -> a.isEnabled())
                .orElseThrow(() -> new ResponseStatusException(UNAUTHORIZED));
        String email = user.getEmail();
        if (email == null || email.isBlank())
            throw new ResponseStatusException(CONFLICT, "Ask the administrator to link your email before signing in.");
        var pending = new Pending(UUID.randomUUID(), UUID.randomUUID(), authentication, user.getPasswordHash());
        String code = String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
        int changed = db.update("""
            INSERT INTO login_otp AS o (account_id, challenge, digest, email, sent_at, window_start, sends)
            VALUES (?, ?, ?, ?, now(), now(), 1)
            ON CONFLICT (account_id) DO UPDATE SET
              challenge=excluded.challenge, digest=excluded.digest, email=excluded.email,
              sent_at=now(), attempts=0,
              window_start=CASE WHEN o.window_start <= now()-interval '1 hour' THEN now() ELSE o.window_start END,
              sends=CASE WHEN o.window_start <= now()-interval '1 hour' THEN 1 ELSE o.sends+1 END
            WHERE o.sent_at <= now()-interval '60 seconds'
              AND (o.sends < 5 OR o.window_start <= now()-interval '1 hour')
            """, user.getId(), pending.challenge(), encoder.encode(pending.salt().toString() + code), email);
        if (changed == 0)
            throw new ResponseStatusException(TOO_MANY_REQUESTS, "Wait 60 seconds between codes. Maximum five per hour.");
        sender.send(email, code);
        session.setAttribute(KEY, pending);
    }

    public void resend(HttpSession session) {
        if (!(session.getAttribute(KEY) instanceof Pending p)) throw invalid();
        var account=accounts.findByUsernameIgnoreCase(p.authentication().getName()).orElseThrow(this::invalid);
        if (!account.getPasswordHash().equals(p.passwordHash())) throw invalid();
        begin(p.authentication(),session);
    }

    public Authentication verify(HttpSession session, String code) {
        if (!(session.getAttribute(KEY) instanceof Pending pending)) throw invalid();
        // Return normally on bad codes so the attempt counter commits.
        boolean accepted = Boolean.TRUE.equals(tx.execute(status -> {
            var rows = db.queryForList("""
                SELECT o.digest FROM login_otp o JOIN careerpilot_accounts a ON a.id=o.account_id
                WHERE o.challenge=? AND o.email=a.email AND a.enabled AND a.password_hash=?
                  AND lower(a.username)=lower(?) AND o.attempts < 5
                  AND o.sent_at > clock_timestamp()-interval '5 minutes' FOR UPDATE OF o
                """, String.class, pending.challenge(), pending.passwordHash(), pending.authentication().getName());
            if (rows.isEmpty()) return false;
            boolean ok = encoder.matches(pending.salt().toString() + code, rows.getFirst());
            if (ok) db.update("UPDATE login_otp SET attempts=5, digest='' WHERE challenge=?", pending.challenge());
            else db.update("UPDATE login_otp SET attempts=attempts+1 WHERE challenge=?", pending.challenge());
            return ok;
        }));
        if (!accepted) throw invalid();
        session.removeAttribute(KEY);
        session.setAttribute("signedPasswordHash",pending.passwordHash());
        return pending.authentication();
    }

    private ResponseStatusException invalid() {
        return new ResponseStatusException(BAD_REQUEST, "Invalid or expired code. After five attempts, sign in again.");
    }
}
