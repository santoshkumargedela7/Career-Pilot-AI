package com.careerpilot.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record InterviewRequest (

    @NotBlank(message = "Topic is required")
    String topic,

    @Positive(message = "Experience must be a positive number")
    double experience,

    @Min(value = 1, message = "Question count must be at least 1")
    @Max(value = 50, message = "Question count must not exceed 50")
    int questionCount,

    @NotBlank(message = "Difficulty level is required")
    String difficulty
) {
}
