package com.careerpilot.dto;

import java.util.UUID;

public record VectorSearchResponse(

        Long id,

        UUID documentId,

        String fileName,

        Integer chunkIndex,

        String content,

        String source,

        String category,

        double similarityScore

) {
}