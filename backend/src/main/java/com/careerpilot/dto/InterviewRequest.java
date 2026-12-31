package com.careerpilot.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record InterviewRequest (

    @NotBlank(message = "Topic is required")
    @jakarta.validation.constraints.Size(max=150) String topic,

    @Positive(message = "Experience must be a positive number")
    @Max(80) double experience,

    @NotNull(message = "Question count is required")
    @Min(value = 1, message = "Question count must be at least 1")
    @Max(value = 50, message = "Question count must not exceed 50")
    Integer questionCount,

    @NotBlank(message = "Difficulty level is required")
    String difficulty
) {
    public InterviewRequest {
        if (questionCount == null) {
            questionCount = 10;
        }
    }
}
