package com.careerpilot.dto;

import java.util.List;

public record ChunkResponse(

        String fileName,

        String fileType,

        int totalWords,

        int totalChunks,

        int chunkSize,

        int overlap,

        List<DocumentChunk> chunks

) {
}