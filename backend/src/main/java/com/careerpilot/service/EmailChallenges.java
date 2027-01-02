package com.careerpilot.service;

import com.careerpilot.dto.AuthDtos;
import com.careerpilot.entity.AccountEntity;
import com.careerpilot.repository.AccountRepository;
import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@Service
public class EmailChallenges {
    private final JdbcTemplate db;
    private final TransactionTemplate tx;
    private final PasswordEncoder encoder;
    private final AccountRepository accounts;
    private final AuthService auth;
    private final GmailOtpSender sender;
    private final SecureRandom random=new SecureRandom();
    private final ExecutorService delivery=new ThreadPoolExecutor(2,2,0,TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(20),Thread.ofPlatform().daemon().name("recovery-",0).factory());

    public EmailChallenges(JdbcTemplate db,TransactionTemplate tx,PasswordEncoder encoder,
                           AccountRepository accounts,AuthService auth,GmailOtpSender sender) {
        this.db=db; this.tx=tx; this.encoder=encoder; this.accounts=accounts; this.auth=auth; this.sender=sender;
    }

    @jakarta.annotation.PreDestroy
    void close() { delivery.shutdown(); }

    private record Pending(UUID id, UUID salt, String email, AccountEntity registration, String previousHash) {}
    private record Ticket(Pending pending,String code) {}

    private void password(String value,String confirmation) {
        if(!value.equals(confirmation)) throw new ResponseStatusException(BAD_REQUEST,"Passwords must match.");
        if(value.getBytes(StandardCharsets.UTF_8).length>72)
            throw new ResponseStatusException(BAD_REQUEST,"Password exceeds 72 bytes.");
    }

    public void signup(AuthDtos.SignupRequest input,HttpSession session) {
        password(input.password(),input.confirmPassword());
        sendSignup(auth.prepare(input),session);
    }

    private void sendSignup(AccountEntity account,HttpSession session) {
        Ticket t=issue("signup",account.getEmail(),account,null);
        if(t==null) throw new ResponseStatusException(TOO_MANY_REQUESTS,"Wait 60 seconds. Limit five codes per hour.");
        sender.send(account.getEmail(),t.code(),"registration");
        session.setAttribute("signup",t.pending());
    }

    public void resendSignup(HttpSession session) {
        sendSignup(pending(session,"signup").registration(),session);
    }

    public void confirm(HttpSession session,String code) {
        var p=pending(session,"signup");
        consume("signup",p,code,()->accounts.saveAndFlush(p.registration()));
        session.removeAttribute("signup");
    }

    public void forgot(String address,HttpSession session) {
        String email=address.trim().toLowerCase(Locale.ROOT);
        session.setAttribute("recoveryAddress",email);
        var hashes=db.queryForList("SELECT password_hash FROM careerpilot_accounts WHERE lower(email)=? AND enabled",
                String.class,email);
        String previous=hashes.size()==1?hashes.getFirst():null;
        var t=issue("reset",email,null,previous);
        if(t==null) {
            if(session.getAttribute("reset") instanceof Pending old && !old.email().equals(email))
                session.removeAttribute("reset");
            return;
        }
        session.setAttribute("reset",t.pending());
        if(previous!=null) {
            try {
                delivery.execute(()->{
                    try { sender.send(email,t.code(),"password reset"); }
                    catch(RuntimeException e) { logFailure(); }
                });
            } catch(RejectedExecutionException e) { logFailure(); }
        }
    }

    private static void logFailure() {
        org.slf4j.LoggerFactory.getLogger(EmailChallenges.class).warn("Recovery message could not be delivered");
    }

    public void resendForgot(HttpSession session) {
        if(!(session.getAttribute("recoveryAddress") instanceof String email)) throw invalid();
        forgot(email,session);
    }

    public void reset(HttpSession session,AuthDtos.Reset input) {
        password(input.password(),input.confirmPassword());
        Pending p=pending(session,"reset");
        consume("reset",p,input.code(),()->{
            int count=db.update("""
                UPDATE careerpilot_accounts SET password_hash=?
                WHERE lower(email)=? AND enabled AND password_hash=?
                """,encoder.encode(input.password()),p.email(),p.previousHash());
            if(count!=1) throw invalid();
        });
        session.removeAttribute("reset");
    }

    private Ticket issue(String purpose,String email,AccountEntity registration,String previousHash) {
        Pending p=new Pending(UUID.randomUUID(),UUID.randomUUID(),email,registration,previousHash);
        String code=String.format(Locale.ROOT,"%06d",random.nextInt(1000000));
        db.update("DELETE FROM email_challenges WHERE sent_at < now()-interval '1 day'");
        int n=db.update("""
            INSERT INTO email_challenges AS c(purpose,email,challenge,digest,sent_at,window_start,sends)
            VALUES(?,?,?,?,now(),now(),1)
            ON CONFLICT(purpose,email) DO UPDATE SET
            challenge=excluded.challenge,digest=excluded.digest,sent_at=now(),attempts=0,
            window_start=CASE WHEN c.window_start<=now()-interval '1 hour' THEN now() ELSE c.window_start END,
            sends=CASE WHEN c.window_start<=now()-interval '1 hour' THEN 1 ELSE c.sends+1 END
            WHERE c.sent_at<=now()-interval '60 seconds' AND
              (c.window_start<=now()-interval '1 hour' OR c.sends<5)
            """,purpose,email,p.id(),encoder.encode(p.salt().toString()+code));
        return n==1?new Ticket(p,code):null;
    }

    private Pending pending(HttpSession session,String purpose) {
        if(session.getAttribute(purpose) instanceof Pending p) return p;
        throw invalid();
    }

    private void consume(String purpose,Pending p,String code,Runnable success) {
        boolean accepted=Boolean.TRUE.equals(tx.execute(status->{
            var hashes=db.queryForList("""
                SELECT digest FROM email_challenges WHERE purpose=? AND challenge=? AND email=?
                AND attempts<5 AND sent_at>clock_timestamp()-interval '5 minutes' FOR UPDATE
                """,String.class,purpose,p.id(),p.email());
            if(hashes.isEmpty()) return false;
            if(!encoder.matches(p.salt().toString()+code,hashes.getFirst())) {
                db.update("UPDATE email_challenges SET attempts=attempts+1 WHERE challenge=?",p.id());
                return false;
            }
            success.run();
            db.update("UPDATE email_challenges SET attempts=5,digest='' WHERE challenge=?",p.id());
            return true;
        }));
        if(!accepted) throw invalid();
    }

    private static ResponseStatusException invalid() {
        return new ResponseStatusException(BAD_REQUEST,"Code invalid or expired. Request a new code.");
    }
}
