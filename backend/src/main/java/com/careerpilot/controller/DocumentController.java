package com.careerpilot.controller;

import com.careerpilot.dto.ChunkResponse;
import com.careerpilot.dto.DocumentResponse;
import com.careerpilot.dto.DocumentUploadResponse;
import com.careerpilot.service.ChunkingService;
import com.careerpilot.service.DocumentIngestionService;
import com.careerpilot.service.DocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.careerpilot.dto.DocumentDeleteResponse;
import com.careerpilot.dto.DocumentSummaryResponse;
import com.careerpilot.dto.StoredChunkResponse;

import com.careerpilot.service.DocumentManagementService;

import java.util.List;
import java.util.UUID;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/documents")
@Tag(name = "Document Management APIs")
public class DocumentController {

    private final DocumentService documentService;

    private final ChunkingService chunkingService;

    private final DocumentIngestionService documentIngestionService;

    private final DocumentManagementService documentManagementService;

    public DocumentController(
            DocumentService documentService,
            ChunkingService chunkingService,
            DocumentIngestionService documentIngestionService,
            DocumentManagementService documentManagementService) {

        this.documentService = documentService;
        this.chunkingService = chunkingService;
        this.documentIngestionService = documentIngestionService;
        this.documentManagementService = documentManagementService;
    }
    // Existing API
    @PostMapping(value = "/extract", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Extract text from PDF or DOCX")
    public ResponseEntity<DocumentResponse> extractText(@RequestPart("file") MultipartFile file) {

        return ResponseEntity.ok(documentService.extractText(file));
    }

    // New chunking API
    @PostMapping(value = "/chunks", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Split document into overlapping chunks")
    public ResponseEntity<ChunkResponse> generateChunks(@RequestPart("file") MultipartFile file) {

        return ResponseEntity.ok(chunkingService.chunkDocument(file));
    }


    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload PDF or DOCX and store embeddings")
    public ResponseEntity<DocumentUploadResponse> uploadDocument(@RequestPart("file") MultipartFile file) {

        return ResponseEntity.status(HttpStatus.CREATED).body(documentIngestionService.uploadDocument(file));
    }

    @GetMapping("/all")
    @Operation(summary = "Retrieve all uploaded documents")
    public ResponseEntity<List<DocumentSummaryResponse>>
    getAllDocuments(@org.springframework.web.bind.annotation.RequestParam(name="page",defaultValue="0") int page) {

        return ResponseEntity.ok(
                documentManagementService.getPage(page)
        );
    }

    @GetMapping("/{documentId}")
    @Operation(summary = "Retrieve document details by ID")
    public ResponseEntity<DocumentSummaryResponse>
    getDocumentById(
            @PathVariable("documentId") UUID documentId) {

        return ResponseEntity.ok(
                documentManagementService.getDocumentById(
                        documentId
                )
        );
    }

    @GetMapping("/{documentId}/chunks")
    @Operation(summary = "Retrieve stored document chunks")
    public ResponseEntity<List<StoredChunkResponse>>
    getDocumentChunks(
            @PathVariable("documentId") UUID documentId) {

        return ResponseEntity.ok(
                documentManagementService.getDocumentChunks(
                        documentId
                )
        );
    }

    @DeleteMapping("/{documentId}")
    @Operation(summary = "Delete document and all its embeddings")
    public ResponseEntity<DocumentDeleteResponse>
    deleteDocument(
            @PathVariable("documentId") UUID documentId) {

        return ResponseEntity.ok(
                documentManagementService.deleteDocument(
                        documentId
                )
        );
    }
}