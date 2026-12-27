package com.careerpilot.controller;

import com.careerpilot.dto.AuthDtos;
import com.careerpilot.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextLogoutHandler logoutHandler = new SecurityContextLogoutHandler();

    public AuthController(AuthService authService, AuthenticationManager authenticationManager) {
        this.authService = authService;
        this.authenticationManager = authenticationManager;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody AuthDtos.LoginRequest request,
                                   HttpServletRequest httpRequest) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        httpRequest.getSession(true).setAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
        return ResponseEntity.ok().body(java.util.Map.of("ok", true));
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(Authentication authentication, HttpServletRequest request,
                                    jakarta.servlet.http.HttpServletResponse response) {
        logoutHandler.logout(request, response, authentication);
        return ResponseEntity.ok().body(java.util.Map.of("ok", true));
    }

    @PostMapping("/signup/request")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void signupRequest(@Valid @RequestBody AuthDtos.SignupRequest request) {
        authService.requestSignup(request);
    }

    @PostMapping("/signup/verify")
    public ResponseEntity<?> signupVerify(@Valid @RequestBody AuthDtos.VerifyOtpRequest request) {
        authService.verifySignup(request);
        return ResponseEntity.ok().body(java.util.Map.of("ok", true));
    }

    @PostMapping("/forgot/request")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void forgotRequest(@Valid @RequestBody AuthDtos.OtpRequest request) {
        authService.requestPasswordReset(request);
    }

    @PostMapping("/forgot/reset")
    public ResponseEntity<?> resetPassword(@Valid @RequestBody AuthDtos.ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ResponseEntity.ok().body(java.util.Map.of("ok", true));
    }
}
