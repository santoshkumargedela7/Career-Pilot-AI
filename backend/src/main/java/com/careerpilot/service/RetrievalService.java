package com.careerpilot.service;

import com.careerpilot.config.CareerPilotProperties;
import com.careerpilot.dto.VectorSearchRequest;
import java.util.*;
import org.springframework.stereotype.Service;

@Service
public class RetrievalService {
    public record Passage(Long referenceId, Integer chunkIndex, String content, double similarityScore) {}
    private final VectorService vectors;
    private final CareerPilotProperties settings;

    public RetrievalService(VectorService vectors, CareerPilotProperties settings) {
        this.vectors = vectors;
        this.settings = settings;
    }

    public List<Passage> retrieve(UUID id, String question) {
        var request = new VectorSearchRequest(question, settings.defaultTopK(),
                settings.agentThreshold(), Objects.requireNonNull(id));
        return vectors.searchDocuments(request).stream()
                .map(d -> new Passage(d.id(), d.chunkIndex(), d.content(), d.similarityScore()))
                .toList();
    }
}
