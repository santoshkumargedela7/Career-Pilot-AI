package com.careerpilot.service;

import com.careerpilot.repository.AccountRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

@Service
public class CurrentUserService {
    private final AccountRepository accounts;
    public CurrentUserService(AccountRepository accounts) { this.accounts = accounts; }

    public Long id() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken)
            throw new ResponseStatusException(UNAUTHORIZED);
        return accounts.findByUsernameIgnoreCase(auth.getName())
                .filter(a -> a.isEnabled()).orElseThrow(() -> new ResponseStatusException(UNAUTHORIZED)).getId();
    }
}
