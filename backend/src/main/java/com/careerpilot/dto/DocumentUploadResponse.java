package com.careerpilot.dto;

import java.util.UUID;

public record DocumentUploadResponse(

        UUID documentId,

        String fileName,

        String fileType,

        int totalWords,

        int totalChunks,

        int embeddingDimensions,

        int storedChunks,

        String message

) {
}