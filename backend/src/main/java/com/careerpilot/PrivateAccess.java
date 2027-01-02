package com.careerpilot;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.core.userdetails.User;
import com.careerpilot.repository.AccountRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;

@Configuration
public class PrivateAccess {
    private final AccountRepository accounts;

    public PrivateAccess(AccountRepository accounts) {
        this.accounts = accounts;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(PasswordEncoder passwordEncoder) {
        return username -> accounts.findByUsernameIgnoreCase(username)
                .filter(account -> account.isEnabled())
                .map(account -> User.withUsername(account.getUsername())
                        .password(account.getPasswordHash())
                        .roles("USER")
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("Account not found"));
    }

    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    SecurityFilterChain access(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/index.html", "/privacy", "/terms", "/login", "/assets/**", "/icon.svg",
                                "/icon-192.png", "/icon-512.png", "/flight.svg",
                                "/manifest.webmanifest", "/favicon.ico", "/api/v1/auth/**",
                                "/api/v1/session/csrf", "/api/v1/session/status",
                                "/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers("/api/v1/vectors/**","/api/v1/embeddings/**","/actuator/**").denyAll()
                        .anyRequest().authenticated())
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(
                        (request, response, exception) -> response.setStatus(401)))
                .build();
    }
}
