package com.careerpilot.dto;

import java.time.Instant;

public record InterviewSummaryResponse(Long id, String topic, double experience,
        String difficulty, int questionCount, Instant createdAt) {}
