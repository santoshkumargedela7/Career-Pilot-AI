package com.careerpilot.dto;

import jakarta.validation.constraints.NotBlank;

public record SimilarityRequest(

        @NotBlank
        String text1,

        @NotBlank
        String text2

) {
}