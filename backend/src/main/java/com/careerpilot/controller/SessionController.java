package com.careerpilot.controller;

import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;

@RestController
public class SessionController {
    @org.springframework.beans.factory.annotation.Autowired private com.careerpilot.service.SignupInvite invite;
    @org.springframework.beans.factory.annotation.Value("${careerpilot.signup:false}") private boolean signup;
    @GetMapping("/api/v1/session/csrf")
    public CsrfToken csrf(CsrfToken token) {
        return token;
    }

    @GetMapping("/api/v1/session/status")
    public Map<String, Object> status(Authentication authentication) {
        boolean authenticated = authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
        return Map.of("authenticated", authenticated, "signup", invite.configured() ? invite.open() : signup, "username", authenticated ? authentication.getName() : "");
    }
}
