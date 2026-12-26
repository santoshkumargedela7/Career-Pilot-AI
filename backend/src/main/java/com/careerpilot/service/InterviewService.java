package com.careerpilot.service;
import com.careerpilot.dto.InterviewSummaryResponse;
import com.careerpilot.dto.InterviewStatisticsResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import com.careerpilot.agent.InterviewAgent;
import com.careerpilot.dto.InterviewHistoryResponse;
import com.careerpilot.dto.InterviewRequest;
import com.careerpilot.dto.InterviewResponse;
import com.careerpilot.entity.InterviewEntity;
import com.careerpilot.repository.InterviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class InterviewService {

    private final InterviewAgent interviewAgent;

    private final InterviewRepository interviewRepository;

    // Generate and save interview
    public InterviewHistoryResponse generateInterview(InterviewRequest request) {

        // Step 1: Call Gemini through InterviewAgent
        InterviewResponse aiResponse = interviewAgent.generateInterview(request);

        // Step 2: Validate AI response
        if (aiResponse == null || aiResponse.questions() == null || aiResponse.questions().size() != request.questionCount()) {

            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI returned an incomplete interview");
        }

        // Step 3: Create entity
        InterviewEntity entity = new InterviewEntity();

        entity.setTopic(request.topic());
        entity.setExperience(request.experience());
        entity.setDifficulty(request.difficulty());
        entity.setQuestionCount(request.questionCount());
        entity.setAiResponse(aiResponse);

        // Step 4: Save into PostgreSQL
        InterviewEntity savedEntity = interviewRepository.save(entity);

        // Step 5: Convert entity into response DTO
        return mapToResponse(savedEntity);
    }

    // Retrieve all previous interviews
    public List<InterviewHistoryResponse> getAllInterviews() {

        return interviewRepository.findAllByOrderByCreatedAtDesc().stream().map(this::mapToResponse).toList();
    }

    // Retrieve interview by ID
    public InterviewHistoryResponse getInterviewById(Long id) {

        InterviewEntity entity = interviewRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Interview not found with ID: " + id));

        return mapToResponse(entity);
    }

    // Retrieve interviews by topic
    public List<InterviewHistoryResponse> getByTopic(String topic) {

        return interviewRepository.findByTopicIgnoreCaseOrderByCreatedAtDesc(topic).stream().map(this::mapToResponse).toList();
    }

    // Convert Entity into DTO
    private InterviewHistoryResponse mapToResponse(InterviewEntity entity) {

        return new InterviewHistoryResponse(entity.getId(), entity.getTopic(), entity.getExperience(), entity.getDifficulty(), entity.getQuestionCount(), entity.getAiResponse(), entity.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public List<InterviewSummaryResponse> getRecentInterviews(int limit) {
        if (limit < 1 || limit > 20)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Limit must be 1 to 20");
        return interviewRepository.findInterviewSummaries(PageRequest.of(0, limit));
    }

    @Transactional(readOnly = true)
    public List<InterviewSummaryResponse> searchInterviewHistory(String topic) {
        if (topic == null || topic.isBlank() || topic.length() > 255)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Provide a topic up to 255 characters");
        return interviewRepository.findSummariesByTopic(topic.strip(), PageRequest.of(0, 10));
    }

    @Transactional(readOnly = true)
    public InterviewStatisticsResponse getStatistics() {
        return new InterviewStatisticsResponse(interviewRepository.count(),
                interviewRepository.getTotalQuestionCount());
    }
}
