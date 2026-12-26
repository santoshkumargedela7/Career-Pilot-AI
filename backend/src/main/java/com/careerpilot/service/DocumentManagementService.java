package com.careerpilot.service;

import com.careerpilot.dto.DocumentDeleteResponse;
import com.careerpilot.dto.DocumentSummaryResponse;
import com.careerpilot.dto.StoredChunkResponse;
import com.careerpilot.entity.DocumentEmbedding;
import com.careerpilot.repository.DocumentEmbeddingRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class DocumentManagementService {

    private final DocumentEmbeddingRepository repository;

    public DocumentManagementService(DocumentEmbeddingRepository repository) {

        this.repository = repository;
    }

    // Retrieve all uploaded documents
    @Transactional(readOnly = true)
    public List<DocumentSummaryResponse> getAllDocuments() {

        return repository.findAllDocumentSummaries();
    }

    // Retrieve one document using document ID
    @Transactional(readOnly = true)
    public DocumentSummaryResponse getDocumentById(UUID documentId) {

        return repository.findDocumentSummaryById(documentId)

                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found with ID: " + documentId));
    }

    // Retrieve all chunks belonging to a document
    @Transactional(readOnly = true)
    public List<StoredChunkResponse> getDocumentChunks(UUID documentId) {

        List<DocumentEmbedding> documents = repository.findByDocumentIdOrderByChunkIndexAsc(documentId);

        if (documents.isEmpty()) {

            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found with ID: " + documentId);
        }

        return documents.stream()

                .map(document -> new StoredChunkResponse(

                        document.getId(),

                        document.getDocumentId(),

                        document.getFileName(),

                        document.getChunkIndex(),

                        document.getStartWord(),

                        document.getEndWord(),

                        document.getWordCount(),

                        document.getContent(),

                        document.getEmbedding().length))

                .toList();
    }

    // Delete complete document and associated embeddings
    @Transactional
    public DocumentDeleteResponse deleteDocument(UUID documentId) {

        int deletedChunks = repository.deleteDocumentChunks(documentId);

        if (deletedChunks == 0) {

            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found with ID: " + documentId);
        }

        return new DocumentDeleteResponse(documentId, deletedChunks, "Document and embeddings deleted successfully");
    }
}