package com.careerpilot.controller;

import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SessionController {
    @GetMapping("/api/v1/session/csrf")
    public CsrfToken csrf(CsrfToken token) {
        return token;
    }
}
