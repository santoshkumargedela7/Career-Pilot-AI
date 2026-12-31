package com.careerpilot.repository;

import com.careerpilot.dto.DocumentSummaryResponse;
import com.careerpilot.entity.DocumentEmbedding;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DocumentEmbeddingRepository extends JpaRepository<DocumentEmbedding, Long> {

    boolean existsByAccountIdAndContent(Long owner, String content);
    Optional<DocumentEmbedding> findByAccountIdAndId(Long owner, Long id);
    List<DocumentEmbedding> findByAccountIdAndDocumentIdOrderByChunkIndexAsc(Long owner, UUID documentId);
    List<DocumentEmbedding> findByAccountIdOrderByIdDesc(Long owner, org.springframework.data.domain.Pageable page);
    List<DocumentEmbedding> findByAccountIdAndIdLessThanOrderByIdDesc(Long owner, Long cursor, org.springframework.data.domain.Pageable page);

    // Retrieve all uploaded document summaries
    @Query("""
            SELECT new com.careerpilot.dto.DocumentSummaryResponse(
                d.documentId,
                d.fileName,
                d.fileType,
                COUNT(d),
                MIN(d.createdAt)
            )
            FROM DocumentEmbedding d
            WHERE d.accountId = :owner AND d.documentId IS NOT NULL
            GROUP BY d.documentId, d.fileName, d.fileType
            ORDER BY MIN(d.createdAt) DESC
            """)
    List<DocumentSummaryResponse> findAllDocumentSummaries(@Param("owner") Long owner, org.springframework.data.domain.Pageable page);

    // Retrieve one uploaded document summary
    @Query("""
            SELECT new com.careerpilot.dto.DocumentSummaryResponse(
                d.documentId,
                d.fileName,
                d.fileType,
                COUNT(d),
                MIN(d.createdAt)
            )
            FROM DocumentEmbedding d
            WHERE d.accountId = :owner AND d.documentId = :documentId
            GROUP BY d.documentId, d.fileName, d.fileType
            """)
    Optional<DocumentSummaryResponse> findDocumentSummaryById(@Param("owner") Long owner, @Param("documentId") UUID documentId);

    // Delete all chunks belonging to one document
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            DELETE FROM DocumentEmbedding d
            WHERE d.accountId = :owner AND d.documentId = :documentId
            """)
    int deleteDocumentChunks(@Param("owner") Long owner, @Param("documentId") UUID documentId);
}