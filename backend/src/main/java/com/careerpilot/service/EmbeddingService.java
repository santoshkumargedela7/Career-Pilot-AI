package com.careerpilot.service;

import com.careerpilot.dto.EmbeddingRequest;
import com.careerpilot.dto.EmbeddingResponse;
import com.careerpilot.dto.SimilarityRequest;
import com.careerpilot.dto.SimilarityResponse;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Service;

@Service
public class EmbeddingService {

    private final EmbeddingModel embeddingModel;

    // Constructor injection
    public EmbeddingService(EmbeddingModel embeddingModel) {
        this.embeddingModel = embeddingModel;
    }

    public EmbeddingResponse generateEmbedding(EmbeddingRequest request) {

        // Step 1: Extract text from request
        String text = request.text();

        // Step 2: Convert text into numerical vector
        float[] vector = embeddingModel.embed(text);

        // Step 3: Get number of dimensions
        int dimensions = vector.length;

        // Step 4: Return embedding response
        return new EmbeddingResponse(text, dimensions, vector);
    }

    public SimilarityResponse compareTexts(SimilarityRequest request) {

        // Generate embedding for first sentence
        float[] vector1 = embeddingModel.embed(request.text1());

        // Generate embedding for second sentence
        float[] vector2 = embeddingModel.embed(request.text2());

        // Calculate cosine similarity
        double score = calculateCosineSimilarity(vector1, vector2);

        return new SimilarityResponse(request.text1(), request.text2(), score);
    }

    private double calculateCosineSimilarity(float[] vector1, float[] vector2) {

        // Both vectors must have equal dimensions
        if (vector1.length != vector2.length) {

            throw new IllegalArgumentException("Vector dimensions must be equal");
        }

        double dotProduct = 0.0;
        double magnitude1 = 0.0;
        double magnitude2 = 0.0;

        for (int i = 0; i < vector1.length; i++) {

            // Calculate dot product
            dotProduct += (double) vector1[i] * vector2[i];

            // Calculate squared magnitude of vector 1
            magnitude1 += (double) vector1[i] * vector1[i];

            // Calculate squared magnitude of vector 2
            magnitude2 += (double) vector2[i] * vector2[i];
        }

        // Prevent division by zero
        if (magnitude1 == 0 || magnitude2 == 0) {

            throw new IllegalArgumentException("Cannot compare zero vectors");
        }

        // Apply cosine similarity formula
        return dotProduct / (Math.sqrt(magnitude1) * Math.sqrt(magnitude2));
    }
}