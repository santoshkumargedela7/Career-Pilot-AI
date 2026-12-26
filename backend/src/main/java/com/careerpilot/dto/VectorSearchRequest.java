package com.careerpilot.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

public record VectorSearchRequest(

        @NotBlank(message = "Query cannot be empty") String query,

        @Min(1) @Max(20) int topK,

        @DecimalMin("-1.0") @DecimalMax("1.0") Double similarityThreshold,

        UUID documentId

) {

    // Preserve existing three-argument constructor usage
    public VectorSearchRequest(String query, int topK, Double similarityThreshold) {

        this(query, topK, similarityThreshold, null);
    }
}