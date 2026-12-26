package com.careerpilot.dto;

import java.util.List;

public record InterviewResponse(
        String topic,
        List<InterviewQuestion> questions
) {
}
