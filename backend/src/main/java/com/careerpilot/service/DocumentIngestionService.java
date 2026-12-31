package com.careerpilot.service;

import com.careerpilot.config.CareerPilotProperties;

import com.careerpilot.dto.ChunkResponse;
import com.careerpilot.dto.DocumentChunk;
import com.careerpilot.dto.DocumentUploadResponse;
import com.careerpilot.entity.DocumentEmbedding;
import com.careerpilot.repository.DocumentEmbeddingRepository;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class DocumentIngestionService {
    private final CurrentUserService user;
    private final CareerPilotProperties settings;

    private final ChunkingService chunkingService;

    private final EmbeddingModel embeddingModel;

    private final DocumentEmbeddingRepository repository;

    // Constructor injection
    public DocumentIngestionService(CurrentUserService user, ChunkingService chunkingService, EmbeddingModel embeddingModel, DocumentEmbeddingRepository repository, CareerPilotProperties settings) {
        this.settings = settings;

        this.chunkingService = chunkingService;
        this.embeddingModel = embeddingModel;
        this.user = user;
        this.repository = repository;
    }

    public DocumentUploadResponse uploadDocument(MultipartFile file) {

        // Step 1: Extract and chunk the document
        ChunkResponse chunkResponse = chunkingService.chunkDocument(file);

        // Step 2: Validate generated chunks
        if (chunkResponse.chunks().isEmpty()) {

            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No document chunks generated");
        }

        // Limit embedding calls for this learning application
        if (chunkResponse.totalChunks() > settings.maxChunks()) {

            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Maximum " + settings.maxChunks() + " chunks allowed per upload");
        }

        // Step 3: Generate a unique document identifier
        Long owner = user.id();
        UUID documentId = UUID.randomUUID();

        // Step 4: Prepare entity collection
        List<DocumentEmbedding> embeddings = new ArrayList<>();

        // Step 5: Iterate through document chunks
        var vectors = AiCalls.run(() -> chunkResponse.chunks().stream().map(c -> embeddingModel.embed(c.content())).toList());
        int position=0;
        for (DocumentChunk chunk : chunkResponse.chunks()) {

            // Generate embedding for the current chunk
            float[] vector = vectors.get(position++);

            // Validate embedding dimensions
            if (vector == null || vector.length != settings.dimensions()) {

                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Invalid embedding dimensions");
            }

            // Create database entity
            DocumentEmbedding entity = new DocumentEmbedding();

            // Set document metadata
            entity.setAccountId(owner);
            entity.setDocumentId(documentId);
            entity.setFileName(chunkResponse.fileName());
            entity.setFileType(chunkResponse.fileType());

            // Set chunk metadata
            entity.setChunkIndex(chunk.chunkIndex());
            entity.setStartWord(chunk.startWord());
            entity.setEndWord(chunk.endWord());
            entity.setWordCount(chunk.wordCount());

            // Set content and vector
            entity.setContent(chunk.content());
            entity.setEmbedding(vector);

            // Set additional metadata
            entity.setSource("uploaded-document");
            entity.setCategory("resume");

            // Add entity to collection
            embeddings.add(entity);
        }

        // Step 6: Save all generated embeddings
        List<DocumentEmbedding> savedDocuments = repository.saveAll(embeddings);

        // Step 7: Return upload summary
        return new DocumentUploadResponse(documentId, chunkResponse.fileName(), chunkResponse.fileType(), chunkResponse.totalWords(), chunkResponse.totalChunks(), settings.dimensions(), savedDocuments.size(), "Document processed and embeddings stored successfully");
    }
}