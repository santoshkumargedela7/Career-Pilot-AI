package com.careerpilot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AgentRequest(

        @NotBlank(message = "Message cannot be empty")
        @Size(max = 3000)
        String message

) {
}