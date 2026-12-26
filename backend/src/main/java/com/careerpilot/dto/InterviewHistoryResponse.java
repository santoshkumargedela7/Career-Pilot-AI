package com.careerpilot.dto;

import java.time.Instant;

public record InterviewHistoryResponse(

        Long id,

        String topic,

        double experience,

        String difficulty,

        int questionCount,

        InterviewResponse aiResponse,

        Instant createdAt

) {
}