package com.careerpilot;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class PrivateAccess {
    public PrivateAccess(@org.springframework.beans.factory.annotation.Value("${PILOT_PASSWORD}") String password) {
        if (password.isBlank() || password.length() < 20) {
            throw new IllegalArgumentException("Set PILOT_PASSWORD to a strong password of 20 or more characters");
        }
    }

    @Bean
    SecurityFilterChain access(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
                .formLogin(Customizer.withDefaults())
                .logout(logout -> logout.logoutSuccessUrl("/login?logout"))
                .build();
    }
}
