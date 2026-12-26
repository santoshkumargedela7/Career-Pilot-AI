package com.careerpilot.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("careerpilot.ai")
public record CareerPilotProperties(int dimensions, int chunkSize, int overlap,
        int maxPages, int maxChunks, int defaultTopK, int maxTopK,
        double similarityThreshold, double agentThreshold) {
    public CareerPilotProperties {
        if (dimensions < 1 || chunkSize < 1 || overlap < 0 || overlap >= chunkSize
                || maxPages < 1 || maxChunks < 1 || defaultTopK < 1
                || defaultTopK > maxTopK || maxTopK > 20
                || !(Math.abs(similarityThreshold) <= 1) || !(Math.abs(agentThreshold) <= 1)) {
            throw new IllegalArgumentException("Invalid careerpilot.ai limits or thresholds");
        }
    }
}
