package com.careerpilot.dto;

import java.util.UUID;

public record RagSource(

        Long chunkId,

        UUID documentId,

        String fileName,

        Integer chunkIndex,

        String source,

        String category,

        String content,

        double similarityScore

) {
}