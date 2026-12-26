package com.careerpilot.dto;

import java.time.Instant;
import java.util.UUID;

public record DocumentSummaryResponse(

        UUID documentId,

        String fileName,

        String fileType,

        Long totalChunks,

        Instant uploadedAt

) {
}