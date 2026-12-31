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

    long countByAccountId(Long owner);
    java.util.Optional<InterviewEntity> findByAccountIdAndRequestId(Long owner, java.util.UUID requestId);
    java.util.Optional<InterviewEntity> findByAccountIdAndId(Long owner, Long id);

    List<InterviewEntity>
    findTop20ByAccountIdAndTopicIgnoreCaseOrderByCreatedAtDesc(Long owner, String topic);

    String SUMMARY = """
            select new com.careerpilot.dto.InterviewSummaryResponse(
                i.id, i.topic, i.experience, i.difficulty, i.questionCount, i.createdAt)
            from InterviewEntity i where i.accountId = :owner
            """;
    String LATEST = " order by i.createdAt desc, i.id desc";

    @Query(SUMMARY + LATEST)
    List<InterviewSummaryResponse> findInterviewSummaries(@Param("owner") Long owner, Pageable page);

    @Query(SUMMARY + " and locate(lower(:topic), lower(i.topic)) > 0" + LATEST)
    List<InterviewSummaryResponse> findSummariesByTopic(@Param("owner") Long owner, @Param("topic") String topic, Pageable page);

    @Query("select coalesce(sum(i.questionCount), 0) from InterviewEntity i where i.accountId = :owner")
    Long getTotalQuestionCount(@Param("owner") Long owner);
}
