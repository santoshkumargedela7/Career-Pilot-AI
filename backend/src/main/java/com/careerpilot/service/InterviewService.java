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
    private final CurrentUserService user;

    private final InterviewAgent interviewAgent;

    private final InterviewRepository interviewRepository;

    // Generate and save interview
    public InterviewHistoryResponse generateInterview(InterviewRequest request, java.util.UUID requestId) {
        Long owner=user.id();
        if(requestId!=null){
            var prior=interviewRepository.findByAccountIdAndRequestId(owner,requestId);
            if(prior.isPresent()) return mapToResponse(prior.get());
        }

        // Step 1: Call Gemini through InterviewAgent
        InterviewResponse aiResponse = interviewAgent.generateInterview(request);

        // Step 2: Validate AI response
        if (aiResponse == null || aiResponse.questions() == null || aiResponse.questions().size() != request.questionCount() ||
                aiResponse.questions().stream().anyMatch(q -> q==null || q.question()==null || q.question().isBlank() || q.answer()==null || q.answer().isBlank())) {

            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI returned an incomplete interview");
        }

        // Step 3: Create entity
        InterviewEntity entity = new InterviewEntity();

        entity.setAccountId(owner);
        entity.setRequestId(requestId);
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
    public List<InterviewSummaryResponse> getAllInterviews(int page) {

        if (page < 0 || page > 100000) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return interviewRepository.findInterviewSummaries(user.id(), PageRequest.of(page,20));
    }

    // Retrieve interview by ID
    public InterviewHistoryResponse getInterviewById(Long id) {

        InterviewEntity entity = interviewRepository.findByAccountIdAndId(user.id(), id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Interview not found with ID: " + id));

        return mapToResponse(entity);
    }

    // Retrieve interviews by topic
    public List<InterviewHistoryResponse> getByTopic(String topic) {

        return interviewRepository.findTop20ByAccountIdAndTopicIgnoreCaseOrderByCreatedAtDesc(user.id(), topic).stream().map(this::mapToResponse).toList();
    }

    // Convert Entity into DTO
    private InterviewHistoryResponse mapToResponse(InterviewEntity entity) {

        return new InterviewHistoryResponse(entity.getId(), entity.getTopic(), entity.getExperience(), entity.getDifficulty(), entity.getQuestionCount(), entity.getAiResponse(), entity.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public List<InterviewSummaryResponse> getRecentInterviews(int limit) {
        if (limit < 1 || limit > 20)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Limit must be 1 to 20");
        return interviewRepository.findInterviewSummaries(user.id(), PageRequest.of(0, limit));
    }

    @Transactional(readOnly = true)
    public List<InterviewSummaryResponse> searchInterviewHistory(String topic) {
        if (topic == null || topic.isBlank() || topic.length() > 255)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Provide a topic up to 255 characters");
        return interviewRepository.findSummariesByTopic(user.id(), topic.strip(), PageRequest.of(0, 10));
    }

    @Transactional(readOnly = true)
    public InterviewStatisticsResponse getStatistics() {
        return new InterviewStatisticsResponse(interviewRepository.countByAccountId(user.id()),
                interviewRepository.getTotalQuestionCount(user.id()));
    }
}
