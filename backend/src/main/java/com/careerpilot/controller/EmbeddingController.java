package com.careerpilot.controller;

import com.careerpilot.dto.EmbeddingRequest;
import com.careerpilot.dto.EmbeddingResponse;
import com.careerpilot.service.EmbeddingService;
import com.careerpilot.dto.SimilarityRequest;
import com.careerpilot.dto.SimilarityResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/embeddings")
@Tag(name = "Embedding AI APIs")
public class EmbeddingController {

    private final EmbeddingService embeddingService;

    public EmbeddingController(
            EmbeddingService embeddingService) {

        this.embeddingService = embeddingService;
    }

    @PostMapping("/generate")
    @Operation(summary = "Convert text into an embedding vector")
    public ResponseEntity<EmbeddingResponse> generateEmbedding(
            @Valid @RequestBody EmbeddingRequest request) {

        return ResponseEntity.ok(
                embeddingService.generateEmbedding(request)
        );
    }

    @PostMapping("/similarity")
    @Operation(summary = "Compare semantic similarity between two texts")
    public ResponseEntity<SimilarityResponse> compareTexts(
            @Valid @RequestBody SimilarityRequest request) {

        return ResponseEntity.ok(
                embeddingService.compareTexts(request)
        );
    }
}