package com.careerpilot.controller;
import com.careerpilot.dto.InterviewSummaryResponse;
import com.careerpilot.dto.InterviewStatisticsResponse;

import com.careerpilot.agent.InterviewAgent;
import com.careerpilot.dto.InterviewHistoryResponse;
import com.careerpilot.dto.InterviewRequest;
import com.careerpilot.dto.InterviewResponse;
import com.careerpilot.service.InterviewService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/v1/interviews")
@Tag(name = "Interview AI Agent")
public class InterviewController {

    private final InterviewService interviewService;

    private final InterviewAgent interviewAgent;

    // Constructor injection
    public InterviewController(InterviewService interviewService,
                               InterviewAgent interviewAgent) {

        this.interviewService = interviewService;
        this.interviewAgent = interviewAgent;
    }

    // 1. Generate questions in text format
    @GetMapping("/question")
    @Operation(summary = "Generate interview questions in text format")
    public String generateQuestion(
            @RequestParam("topic") String topic,
            @RequestParam(value = "count", defaultValue = "10") int count) {

        if (topic.isBlank() || topic.length()>150 || count < 1 || count > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Question count must be between 1 and 50");
        }

        return interviewAgent.generateQuestion(topic, count);
    }

    // 2. Generate structured JSON without saving
    @PostMapping("/preview")
    @Operation(summary = "Generate interview without saving")
    public ResponseEntity<InterviewResponse> previewInterview(
            @Valid @RequestBody InterviewRequest request) {

        return ResponseEntity.ok(
                interviewAgent.generateInterview(request)
        );
    }

    // 3. Generate and save interview in PostgreSQL
    @PostMapping("/generate")
    @Operation(summary = "Generate and save interview questions")
    public ResponseEntity<InterviewHistoryResponse> generateInterview(
            @RequestHeader(name="Idempotency-Key",required=false) java.util.UUID requestId,
            @Valid @RequestBody InterviewRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(interviewService.generateInterview(request, requestId));
    }

    // 4. Retrieve all interview history
    @GetMapping("/history")
    @Operation(summary = "Get interview history")
    public ResponseEntity<List<InterviewSummaryResponse>>
    getAllInterviews(@RequestParam(name="page", defaultValue="0") int page) {

        return ResponseEntity.ok(
                interviewService.getAllInterviews(page)
        );
    }

    // 5. Retrieve interview by ID
    @GetMapping("/{id}")
    @Operation(summary = "Get interview by ID")
    public ResponseEntity<InterviewHistoryResponse>
    getInterviewById(@PathVariable("id") Long id) {

        return ResponseEntity.ok(
                interviewService.getInterviewById(id)
        );
    }

    // 6. Retrieve interviews by topic
    @GetMapping("/topic")
    @Operation(summary = "Get interviews by topic")
    public ResponseEntity<List<InterviewHistoryResponse>>
    getByTopic(@RequestParam("topic") String topic) {

        return ResponseEntity.ok(
                interviewService.getByTopic(topic)
        );
    }

    @GetMapping("/recent")
    public List<InterviewSummaryResponse> recent(@RequestParam(name="limit", defaultValue="5") int limit) {
        return interviewService.getRecentInterviews(limit);
    }

    @GetMapping("/statistics")
    public InterviewStatisticsResponse statistics() {
        return interviewService.getStatistics();
    }

    @GetMapping("/search")
    public List<InterviewSummaryResponse> search(@RequestParam("topic") String topic) {
        return interviewService.searchInterviewHistory(topic);
    }
}
