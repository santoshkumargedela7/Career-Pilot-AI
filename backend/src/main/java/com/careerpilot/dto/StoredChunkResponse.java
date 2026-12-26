package com.careerpilot.dto;

import java.util.UUID;

public record StoredChunkResponse(

        Long id,

        UUID documentId,

        String fileName,

        Integer chunkIndex,

        Integer startWord,

        Integer endWord,

        Integer wordCount,

        String content,

        int embeddingDimensions

) {
}