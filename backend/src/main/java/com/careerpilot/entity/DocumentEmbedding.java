package com.careerpilot.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "document_embeddings")
@Getter
@Setter
@NoArgsConstructor
public class DocumentEmbedding {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name="account_id", updatable=false)
    private Long accountId;

    // Unique identifier for the complete document
    @Column(name = "document_id")
    private UUID documentId;

    @Column(name = "file_name")
    private String fileName;

    @Column(name = "file_type", length = 20)
    private String fileType;

    @Column(name = "chunk_index")
    private Integer chunkIndex;

    @Column(name = "start_word")
    private Integer startWord;

    @Column(name = "end_word")
    private Integer endWord;

    @Column(name = "word_count")
    private Integer wordCount;

    // Actual document chunk content
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    // Generated embedding vector
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "embedding", columnDefinition = "real[]", nullable = false)
    private float[] embedding;

    private String source;

    @Column(length = 100)
    private String category;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;
}