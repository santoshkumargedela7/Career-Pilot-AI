package com.careerpilot.config;

import java.io.*;
import java.nio.charset.StandardCharsets;
import org.springframework.core.io.ClassPathResource;

public final class Prompts {
    private Prompts() {}

    public static String read(String name) {
        try (var input = new ClassPathResource("prompts/" + name + ".txt").getInputStream()) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException("Cannot read prompt " + name, ex);
        }
    }
}
