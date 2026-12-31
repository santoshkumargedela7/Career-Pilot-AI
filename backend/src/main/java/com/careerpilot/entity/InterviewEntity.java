package com.careerpilot.entity;

import com.careerpilot.dto.InterviewResponse;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "interview_history")
@Getter
@Setter
@NoArgsConstructor
public class InterviewEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name="account_id", updatable=false)
    private Long accountId;
    @Column(name="request_id", updatable=false)
    private java.util.UUID requestId;

    @Column(nullable = false)
    private String topic;

    @Column(nullable = false)
    private double experience;

    @Column(nullable = false)
    private String difficulty;

    @Column(name = "question_count", nullable = false)
    private int questionCount;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(
            name = "ai_response",
            columnDefinition = "jsonb",
            nullable = false
    )
    private InterviewResponse aiResponse;

    @CreationTimestamp
    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private Instant createdAt;
}