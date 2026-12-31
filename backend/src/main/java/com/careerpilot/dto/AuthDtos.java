package com.careerpilot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AuthDtos {
    public record LoginRequest(
            @NotBlank @Size(max = 50) String username,
            @NotBlank @Size(min = 6, max = 128) String password) {}

    public record SignupRequest(
            @NotBlank @jakarta.validation.constraints.Pattern(regexp="[a-zA-Z0-9_.-]{3,50}") String username,
            @NotBlank @Size(min = 12, max = 72) String password) {}
}
