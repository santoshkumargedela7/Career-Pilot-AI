package com.careerpilot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AuthDtos {
    public record LoginRequest(
            @NotBlank @Size(max = 50) String username,
            @NotBlank @Size(min = 6, max = 128) String password) {}

    public record Code(@NotBlank @jakarta.validation.constraints.Pattern(regexp="[0-9]{6}") String code) {}

    public record Forgot(@NotBlank @jakarta.validation.constraints.Email @Size(max=254) String email) {}
    public record Reset(@NotBlank @jakarta.validation.constraints.Pattern(regexp="[0-9]{6}") String code,
                        @NotBlank @Size(min=12,max=72) String password,
                        @NotBlank @Size(max=72) String confirmPassword) {}
    public record SignupRequest(
            @NotBlank @Size(max=100) String name,
            @NotBlank @Size(max=72) String confirmPassword,
            @NotBlank @jakarta.validation.constraints.Email @Size(max=254) String email,
            @NotBlank @jakarta.validation.constraints.Pattern(regexp="[a-zA-Z0-9_.-]{3,50}") String username,
            @NotBlank @Size(min = 12, max = 72) String password) {}
}
