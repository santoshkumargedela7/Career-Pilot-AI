package com.careerpilot.dto;

public record EmbeddingResponse(

        String text,

        int dimensions,

        float[] embedding

) {
}