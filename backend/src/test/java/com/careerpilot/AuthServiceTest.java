package com.careerpilot;

import com.careerpilot.dto.AuthDtos;
import com.careerpilot.entity.AccountEntity;
import com.careerpilot.repository.AccountRepository;
import com.careerpilot.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthServiceTest {
    @Test
    void signupStoresNormalizedLoginAddress() {
        AccountRepository accounts = mock(AccountRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        when(accounts.existsByUsernameIgnoreCase("newuser")).thenReturn(false);
        when(encoder.encode("secret1")).thenReturn("encoded-password");

        new AuthService(accounts, encoder).signup(
                new AuthDtos.SignupRequest("Test User","secret1","NewUser@example.org", " newuser ", "secret1"));

        var account = org.mockito.ArgumentCaptor.forClass(AccountEntity.class);
        verify(accounts).save(account.capture());
        assertEquals("newuser", account.getValue().getUsername());
        assertEquals("encoded-password", account.getValue().getPasswordHash());
        assertEquals("newuser@example.org", account.getValue().getEmail());
        assertTrue(account.getValue().isEnabled());
    }
}
