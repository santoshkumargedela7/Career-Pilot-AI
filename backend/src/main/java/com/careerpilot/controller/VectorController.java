package com.careerpilot.controller;

import com.careerpilot.dto.VectorStoreRequest;
import com.careerpilot.dto.VectorStoreResponse;
import com.careerpilot.service.VectorService;
import com.careerpilot.dto.VectorSearchRequest;
import com.careerpilot.dto.VectorSearchResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/vectors")
@Tag(name = "Vector Storage APIs")
public class VectorController {

    private final VectorService vectorService;

    public VectorController(VectorService vectorService) {
        this.vectorService = vectorService;
    }

    // Store document and embedding
    @PostMapping("/store")
    @Operation(summary = "Generate and store document embedding")
    public ResponseEntity<VectorStoreResponse> storeDocument(
            @Valid @RequestBody VectorStoreRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(vectorService.storeDocument(request));
    }

    // Retrieve all documents
    @GetMapping("/all")
    @Operation(summary = "Retrieve all stored documents")
    public ResponseEntity<List<VectorStoreResponse>>
    getAllDocuments() {

        return ResponseEntity.ok(
                vectorService.getAllDocuments()
        );
    }

    // Retrieve a document by ID
    @GetMapping("/{id}")
    @Operation(summary = "Retrieve document by ID")
    public ResponseEntity<VectorStoreResponse> getDocumentById(
            @PathVariable("id") Long id) {

        return ResponseEntity.ok(
                vectorService.getDocumentById(id)
        );
    }

    @PostMapping("/search")
    @Operation(summary = "Search documents using semantic similarity")
    public ResponseEntity<List<VectorSearchResponse>>
    searchDocuments(
            @Valid @RequestBody VectorSearchRequest request) {

        return ResponseEntity.ok(
                vectorService.searchDocuments(request)
        );
    }
}