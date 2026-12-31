package com.careerpilot.tools;

import com.careerpilot.dto.InterviewStatisticsResponse;
import com.careerpilot.dto.InterviewSummaryResponse;
import com.careerpilot.service.InterviewService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.*;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
@Slf4j
@RequiredArgsConstructor
public class InterviewTools implements CareerPilotTool {
    private final InterviewService service;

    @Tool(description = "List the five newest saved interview sessions with IDs and topics.")
    public List<InterviewSummaryResponse> getRecentInterviewHistory() {
        com.careerpilot.service.AiCalls.countTool();
        log.info("TOOL CALLED: getRecentInterviewHistory");
        return service.getRecentInterviews(5);
    }

    @Tool(description = "Find the ten latest saved interview sessions matching part of a topic.")
    public List<InterviewSummaryResponse> searchInterviewsByTopic(
            @ToolParam(description = "Topic such as Java") String topic) {
        com.careerpilot.service.AiCalls.countTool();
        log.info("TOOL CALLED: searchInterviewsByTopic");
        if (topic == null || topic.isBlank() || topic.length() > 255) return List.of();
        return service.searchInterviewHistory(topic);
    }

    @Tool(description = "Retrieve one saved session for revision using an existing numeric interview ID.")
    public Object getInterviewDetails(@ToolParam(description = "Interview session ID") Long interviewId) {
        com.careerpilot.service.AiCalls.countTool();
        log.info("TOOL CALLED: getInterviewDetails");
        if (interviewId == null || interviewId < 1) return "Invalid interview ID";
        try {
            return service.getInterviewById(interviewId);
        } catch (ResponseStatusException ex) {
            if (ex.getStatusCode().value() == 404) return "Interview not found";
            throw ex;
        }
    }

    @Tool(description = "Count saved interview sessions and total requested questions.")
    public InterviewStatisticsResponse getInterviewStatistics() {
        com.careerpilot.service.AiCalls.countTool();
        log.info("TOOL CALLED: getInterviewStatistics");
        return service.getStatistics();
    }
}
