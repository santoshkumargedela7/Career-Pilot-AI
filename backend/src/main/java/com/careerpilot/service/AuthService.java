package com.careerpilot.service;

import com.careerpilot.dto.AuthDtos;
import com.careerpilot.entity.AccountEntity;
import com.careerpilot.repository.AccountRepository;
import jakarta.transaction.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class AuthService {
    private final AccountRepository accounts;
    private final PasswordEncoder passwordEncoder;

    public AuthService(AccountRepository accounts, PasswordEncoder passwordEncoder) {
        this.accounts = accounts;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void signup(AuthDtos.SignupRequest request) {
        accounts.save(prepare(request));
    }

    public AccountEntity prepare(AuthDtos.SignupRequest request) {
        String username = request.username().trim();
        if (accounts.existsByUsernameIgnoreCase(username) || accounts.existsByEmailIgnoreCase(request.email().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username or email unavailable. Try signing in or recovering your password.");
        }

        AccountEntity pending = new AccountEntity();
        pending.setUsername(username);
        pending.setFullName(request.name().trim());
        pending.setEmail(request.email().trim().toLowerCase(java.util.Locale.ROOT));
        pending.setPasswordHash(passwordEncoder.encode(request.password()));
        pending.setEnabled(true);
        return pending;
    }
}
