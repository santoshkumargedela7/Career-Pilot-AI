package com.careerpilot;

import com.careerpilot.config.CareerPilotProperties;
import com.careerpilot.config.Prompts;
import com.careerpilot.dto.InterviewRequest;
import com.careerpilot.repository.InterviewRepository;
import com.careerpilot.service.InterviewService;
import com.careerpilot.tools.InterviewTools;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InterviewFeaturesTest {
    private final InterviewRepository repo = mock(InterviewRepository.class);
    private final com.careerpilot.service.CurrentUserService user = mock(com.careerpilot.service.CurrentUserService.class);
    { when(user.id()).thenReturn(12L); }
    private final InterviewService interviews = new InterviewService(user, null, repo);
    private final InterviewTools tools = new InterviewTools(interviews);

    @Test void totals() {
        when(repo.countByAccountId(12L)).thenReturn(7L);
        when(repo.getTotalQuestionCount(12L)).thenReturn(25L);
        var totals = tools.getInterviewStatistics();
        assertEquals(7L, totals.totalInterviewSessions());
        assertEquals(25L, totals.totalQuestions());
    }

    @Test void summariesAreBounded() {
        tools.getRecentInterviewHistory();
        tools.searchInterviewsByTopic("  Java ");
        verify(repo).findInterviewSummaries(12L, PageRequest.of(0,5));
        verify(repo).findSummariesByTopic(12L, "Java", PageRequest.of(0,10));
        verifyNoMoreInteractions(repo);
    }

    @Test void invalidLimits() {
        assertThrows(ResponseStatusException.class, () -> interviews.getRecentInterviews(21));
        assertThrows(ResponseStatusException.class, () -> interviews.getRecentInterviews(0));
        verifyNoInteractions(repo);
    }

    @Test void checkPrompts() {
        for (String name : new String[]{"agent","interview-json","interview-text","rag"})
            assertFalse(Prompts.read(name).isBlank());
    }

    @Test void interviewCountDefaultsToTenWhenMissing() {
        var request = new InterviewRequest("Java", 4.6, null, "INTERMEDIATE");
        assertEquals(10, request.questionCount());
    }

    @Test void accountSecurityConfigurationCanBeCreated() {
        assertDoesNotThrow(() -> new com.careerpilot.PrivateAccess(mock(com.careerpilot.repository.AccountRepository.class)));
    }

    @Test void rejectNonAdvancingChunks() {
        assertThrows(IllegalArgumentException.class, () ->
                new CareerPilotProperties(768,200,200,20,40,4,20,0.6,0.5));
    }
}
