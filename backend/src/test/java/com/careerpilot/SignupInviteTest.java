package com.careerpilot;

import com.careerpilot.dto.AuthDtos;
import com.careerpilot.entity.AccountEntity;
import com.careerpilot.repository.AccountRepository;
import com.careerpilot.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SignupInviteTest {
    @Test void requiresInvitedMailboxAndSameSession() {
        var repo = mock(AccountRepository.class);
        var mail = mock(GmailOtpSender.class);
        var encoder = new BCryptPasswordEncoder(4);
        String email = "tester@example.org";
        var invite = new SignupInvite(email, repo, new AuthService(repo, encoder), mail, encoder);
        var session = new MockHttpSession();
        assertThrows(ResponseStatusException.class, () -> invite.begin(
            new AuthDtos.SignupRequest("other@example.org","tester","long-passphrase"), session));
        verifyNoInteractions(mail);
        invite.begin(new AuthDtos.SignupRequest(email,"tester","long-passphrase"), session);
        var code = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(mail).send(eq(email), code.capture());
        assertThrows(ResponseStatusException.class, () -> invite.finish(new MockHttpSession(), code.getValue()));
        assertThrows(ResponseStatusException.class, () -> invite.finish(session, "invalid"));
        verify(repo, never()).saveAndFlush(any(AccountEntity.class));
        invite.finish(session, code.getValue());
        verify(repo).saveAndFlush(any(AccountEntity.class));
        assertThrows(ResponseStatusException.class, () -> invite.finish(session, code.getValue()));
        when(repo.existsByEmailIgnoreCase(email)).thenReturn(true);
        assertFalse(invite.open());
    }
}
