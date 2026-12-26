package com.careerpilot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VectorStoreRequest(

        @NotBlank(message = "Content cannot be empty")
        String content,

        @NotBlank(message = "Source cannot be empty")
        @Size(max = 255)
        String source,

        @NotBlank(message = "Category cannot be empty")
        @Size(max = 100)
        String category

) {
}