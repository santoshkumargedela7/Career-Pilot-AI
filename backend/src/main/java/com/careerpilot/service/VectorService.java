package com.careerpilot.service;

import com.careerpilot.config.CareerPilotProperties;

import com.careerpilot.dto.VectorStoreRequest;
import com.careerpilot.dto.VectorStoreResponse;
import com.careerpilot.entity.DocumentEmbedding;
import com.careerpilot.repository.DocumentEmbeddingRepository;
import com.careerpilot.dto.VectorSearchRequest;
import com.careerpilot.dto.VectorSearchResponse;
import com.careerpilot.util.VectorUtils;

import java.util.Comparator;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class VectorService {
    private final CurrentUserService user;
    private final CareerPilotProperties settings;

    private final EmbeddingModel embeddingModel;

    private final DocumentEmbeddingRepository repository;

    public VectorService(CurrentUserService user, EmbeddingModel embeddingModel, DocumentEmbeddingRepository repository, CareerPilotProperties settings) {
        this.settings = settings;

        this.embeddingModel = embeddingModel;
        this.user = user;
        this.repository = repository;
    }

    // Generate and store embedding
    public VectorStoreResponse storeDocument(VectorStoreRequest request) {

        // Step 1: Extract content
        String content = request.content().trim();

        // Step 2: Check duplicate content
        if (repository.existsByAccountIdAndContent(user.id(), content)) {

            throw new ResponseStatusException(HttpStatus.CONFLICT, "Document already exists");
        }

        // Step 3: Generate embedding using Gemini
        float[] vector = embeddingModel.embed(content);

        // Step 4: Validate embedding dimensions
        if (vector == null || vector.length != settings.dimensions()) {

            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Unexpected embedding dimensions");
        }

        // Step 5: Create entity
        DocumentEmbedding document = new DocumentEmbedding();
        document.setAccountId(user.id());

        document.setContent(content);
        document.setEmbedding(vector);
        document.setSource(request.source());
        document.setCategory(request.category());

        // Step 6: Save into PostgreSQL
        DocumentEmbedding savedDocument = repository.save(document);

        // Step 7: Return response
        return mapToResponse(savedDocument, "Document and embedding stored successfully");
    }

    // Retrieve all stored documents
    public List<VectorStoreResponse> getAllDocuments() {

        return repository.findByAccountIdOrderByIdDesc(user.id(), org.springframework.data.domain.PageRequest.of(0,500)).stream().map(document -> mapToResponse(document, "Document retrieved successfully")).toList();
    }

    // Retrieve document by ID
    public VectorStoreResponse getDocumentById(Long id) {

        DocumentEmbedding document = repository.findByAccountIdAndId(user.id(), id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found with ID: " + id));

        return mapToResponse(document, "Document retrieved successfully");
    }

    // Convert entity into response DTO
    private VectorStoreResponse mapToResponse(DocumentEmbedding document, String message) {

        return new VectorStoreResponse(document.getId(), document.getContent(), document.getSource(), document.getCategory(), document.getEmbedding().length, document.getCreatedAt(), message);
    }


    public List<VectorSearchResponse> searchDocuments(VectorSearchRequest request) {

        if (request.topK() < 1 || request.topK() > settings.maxTopK()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid topK");
        }
        // Step 1: Get similarity threshold
        double threshold = request.similarityThreshold() != null ? request.similarityThreshold() : settings.similarityThreshold();

        Long owner=user.id();
        var batch=org.springframework.data.domain.PageRequest.of(0,128);
        List<DocumentEmbedding> documents;

        // Step 3: Check whether document ID is provided
        if (request.documentId() != null) {

            // Retrieve only selected document chunks
            documents = repository.findByAccountIdAndDocumentIdOrderByChunkIndexAsc(owner, request.documentId());

            // Validate document availability
            if (documents.isEmpty()) {

                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found with ID: " + request.documentId());
            }

        } else {

            // Retrieve complete knowledge base
            documents = repository.findByAccountIdOrderByIdDesc(owner, batch);
        }

        // Step 4: Handle empty knowledge base
        if (documents.isEmpty()) {
            return List.of();
        }

        // Step 5: Generate embedding for user question
        float[] queryVector = AiCalls.run(() -> embeddingModel.embed(request.query()));

        // Step 6: Validate query embedding
        if (queryVector == null || queryVector.length != settings.dimensions()) {

            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Invalid query embedding dimensions");
        }

        // Keep only the best passages while scanning one account in bounded pages.
        var rank=Comparator.comparingDouble(VectorSearchResponse::similarityScore)
                .thenComparing(VectorSearchResponse::id);
        var best=new java.util.PriorityQueue<VectorSearchResponse>(rank);
        while (!documents.isEmpty()) {
            for (var d:documents) {
                double score=VectorUtils.cosineSimilarity(queryVector,d.getEmbedding());
                if (!Double.isFinite(score) || score<threshold) continue;
                best.add(new VectorSearchResponse(d.getId(),d.getDocumentId(),d.getFileName(),
                        d.getChunkIndex(),d.getContent(),d.getSource(),d.getCategory(),score));
                if (best.size()>request.topK()) best.poll();
            }
            if(request.documentId()!=null || documents.size()<batch.getPageSize()) break;
            documents=repository.findByAccountIdAndIdLessThanOrderByIdDesc(owner,documents.getLast().getId(),batch);
        }
        return best.stream().sorted(rank.reversed()).toList();
    }
}
