package com.careerpilot.service;

import com.careerpilot.config.CareerPilotProperties;

import com.careerpilot.dto.ChunkResponse;
import com.careerpilot.dto.DocumentChunk;
import com.careerpilot.dto.DocumentResponse;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;



import java.util.List;

@Service
public class ChunkingService {

    private final DocumentService documentService;

    private final int chunkSize;

    private final int overlap;

    // Constructor injection
    public ChunkingService(DocumentService documentService, CareerPilotProperties settings) {
        this.documentService = documentService;
        this.chunkSize = settings.chunkSize();
        this.overlap = settings.overlap();
    }

    public ChunkResponse chunkDocument(MultipartFile file) {

        // Step 1: Extract PDF or DOCX text
        DocumentResponse document = documentService.extractText(file);

        // Step 2: Get extracted text
        String text = document.extractedText();

        // Step 3: Split text into words
        String[] words = text.strip().split("(?U)\\s+");

        // Step 4: Generate chunks
        List<DocumentChunk> chunks = com.careerpilot.util.WordChunks.split(words, chunkSize, overlap);

        // Step 5: Return response
        return new ChunkResponse(document.fileName(), document.fileType(), words.length, chunks.size(), chunkSize, overlap, chunks);
    }
}
