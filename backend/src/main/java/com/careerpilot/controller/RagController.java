package com.careerpilot.controller;

import com.careerpilot.dto.RagRequest;
import com.careerpilot.dto.RagResponse;
import com.careerpilot.service.RagService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/rag")
@Tag(
        name = "RAG AI APIs",
        description = "Retrieval-Augmented Generation APIs"
)
public class RagController {

    private final RagService ragService;

    public RagController(RagService ragService) {
        this.ragService = ragService;
    }

    @PostMapping("/ask")
    @Operation(
            summary = "Ask questions using stored knowledge"
    )
    public ResponseEntity<RagResponse> askQuestion(
            @Valid @RequestBody RagRequest request) {

        return ResponseEntity.ok(
                ragService.askQuestion(request)
        );
    }
}