package com.careerpilot.repository;
import com.careerpilot.dto.InterviewSummaryResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.careerpilot.entity.InterviewEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InterviewRepository
        extends JpaRepository<InterviewEntity, Long> {

    List<InterviewEntity> findAllByOrderByCreatedAtDesc();

    List<InterviewEntity>
    findByTopicIgnoreCaseOrderByCreatedAtDesc(String topic);

    String SUMMARY = """
            select new com.careerpilot.dto.InterviewSummaryResponse(
                i.id, i.topic, i.experience, i.difficulty, i.questionCount, i.createdAt)
            from InterviewEntity i
            """;
    String LATEST = " order by i.createdAt desc, i.id desc";

    @Query(SUMMARY + LATEST)
    List<InterviewSummaryResponse> findInterviewSummaries(Pageable page);

    @Query(SUMMARY + " where locate(lower(:topic), lower(i.topic)) > 0" + LATEST)
    List<InterviewSummaryResponse> findSummariesByTopic(@Param("topic") String topic, Pageable page);

    @Query("select coalesce(sum(i.questionCount), 0) from InterviewEntity i")
    Long getTotalQuestionCount();
}
