package com.careerpilot.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record RagRequest(


        UUID documentId,
        @NotBlank(message = "Question cannot be empty")
        @Size(max = 2000)
        String question,

        @Min(1)
        @Max(10)
        int topK,

        @DecimalMin("-1.0")
        @DecimalMax("1.0")
        Double similarityThreshold

) {
}