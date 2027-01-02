package com.careerpilot.controller;

import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PublicPages {
    @GetMapping(value = "/privacy", produces = MediaType.TEXT_HTML_VALUE)
    public ClassPathResource privacy() {
        return new ClassPathResource("pages/privacy.html");
    }

    @GetMapping(value = "/terms", produces = MediaType.TEXT_HTML_VALUE)
    public ClassPathResource terms() {
        return new ClassPathResource("pages/terms.html");
    }
}
