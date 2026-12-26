package com.careerpilot.dto;

import java.util.List;

public record InterviewQuestion(

        String question,
        String answer,
        String detailedExplanation,
        String internalWorking,
        String javaCodeExample,
        String realTimeProjectScenario,
        List<String> keyPoints,
        List<FollowUpQuestion> followedQuestions
) {
}
