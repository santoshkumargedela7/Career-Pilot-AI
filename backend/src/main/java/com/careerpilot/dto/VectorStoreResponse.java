package com.careerpilot.dto;

import java.time.Instant;

public record VectorStoreResponse(

        Long id,

        String content,

        String source,

        String category,

        int dimensions,

        Instant createdAt,

        String message

) {
}