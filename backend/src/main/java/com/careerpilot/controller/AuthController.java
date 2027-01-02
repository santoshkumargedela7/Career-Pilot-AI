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
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    @org.springframework.beans.factory.annotation.Autowired private com.careerpilot.service.EmailChallenges challenges;
    @org.springframework.beans.factory.annotation.Value("${careerpilot.signup:false}") private boolean signupEnabled;
    private final com.careerpilot.service.LoginOtp otp;
    private final AuthService authService;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextLogoutHandler logoutHandler = new SecurityContextLogoutHandler();

    public AuthController(AuthService authService, AuthenticationManager authenticationManager, com.careerpilot.service.LoginOtp otp) {
        this.otp = otp;
        this.authService = authService;
        this.authenticationManager = authenticationManager;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody AuthDtos.LoginRequest request,
                                   HttpServletRequest httpRequest) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        } catch (BadCredentialsException | org.springframework.security.core.userdetails.UsernameNotFoundException error) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }
        httpRequest.getSession();
        httpRequest.changeSessionId();
        otp.begin(authentication, httpRequest.getSession());
        return ResponseEntity.accepted().body(java.util.Map.of("otpRequired", true));
    }

    @PostMapping("/login/verify")
    public ResponseEntity<?> verify(@Valid @RequestBody AuthDtos.Code request, HttpServletRequest httpRequest) {
        Authentication authentication = otp.verify(httpRequest.getSession(), request.code());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        httpRequest.changeSessionId();
        httpRequest.getSession(false).setAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
        return ResponseEntity.ok().body(java.util.Map.of("ok", true));
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(Authentication authentication, HttpServletRequest request,
                                    jakarta.servlet.http.HttpServletResponse response) {
        logoutHandler.logout(request, response, authentication);
        return ResponseEntity.ok().body(java.util.Map.of("ok", true));
    }

    @PostMapping("/signup")
    public ResponseEntity<?> signup(@Valid @RequestBody AuthDtos.SignupRequest request, HttpServletRequest http) {
        if (!signupEnabled) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Registration is closed");
        challenges.signup(request,http.getSession());
        return ResponseEntity.accepted().body(java.util.Map.of("verifySignup",true));
    }

    @PostMapping("/signup/verify")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void verifySignup(@Valid @RequestBody AuthDtos.Code request,HttpServletRequest http) {
        if (!signupEnabled) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        challenges.confirm(http.getSession(),request.code());
    }

    @PostMapping("/forgot")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void forgot(@Valid @RequestBody AuthDtos.Forgot request,HttpServletRequest http) {
        challenges.forgot(request.email(),http.getSession());
    }

    @PostMapping("/reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reset(@Valid @RequestBody AuthDtos.Reset request,HttpServletRequest http) {
        challenges.reset(http.getSession(),request);
        http.getSession().invalidate();
    }

    @PostMapping("/{purpose:login|signup|forgot}/resend")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resend(@PathVariable String purpose,HttpServletRequest http) {
        var session=http.getSession();
        switch(purpose) {
            case "login" -> otp.resend(session);
            case "signup" -> {
                if(!signupEnabled) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
                challenges.resendSignup(session);
            }
            default -> challenges.resendForgot(session);
        }
    }
}
