package com.careerpilot.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;
import static org.junit.jupiter.api.Assertions.*;

class GmailApiTest {
    @Test void sendsMimeWithBearerToken() throws Exception {
        var builder = RestClient.builder();
        var mock = MockRestServiceServer.bindTo(builder).build();
        var sender = new GmailOtpSender(new JavaMailSenderImpl(), "sender@example.org");
        for (String key : new String[]{"clientId","clientSecret","refreshToken"})
            ReflectionTestUtils.setField(sender, key, "fake");
        var message = new SimpleMailMessage();
        message.setTo("user@example.org");
        message.setSubject("Login");
        message.setText("Code 012345");
        mock.expect(requestTo("https://oauth2.googleapis.com/token"))
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_FORM_URLENCODED))
            .andRespond(withSuccess("{\"access_token\":\"test-token\"}", MediaType.APPLICATION_JSON));
        mock.expect(requestTo("https://gmail.googleapis.com/gmail/v1/users/me/messages/send"))
            .andExpect(header("Authorization", "Bearer test-token"))
            .andExpect(req -> {
                var body = ((org.springframework.mock.http.client.MockClientHttpRequest)req).getBodyAsString();
                String raw = body.split("\"")[3];
                var mime = new String(java.util.Base64.getUrlDecoder().decode(raw));
                assertTrue(mime.contains("To: user@example.org"));
                assertTrue(mime.contains("Code 012345"));
            }).andRespond(withSuccess());
        sender.deliver(builder.build(), message);
        mock.verify();
    }
}
