package com.careerpilot.util;

public final class VectorUtils {

    // Prevent object creation
    private VectorUtils() {
    }

    public static double cosineSimilarity(
            float[] vector1,
            float[] vector2) {

        // Validate input vectors
        if (vector1 == null || vector2 == null) {

            throw new IllegalArgumentException(
                    "Vectors cannot be null"
            );
        }

        // Both vectors must have equal dimensions
        if (vector1.length != vector2.length) {

            throw new IllegalArgumentException(
                    "Vector dimensions must be equal"
            );
        }

        double dotProduct = 0.0;
        double magnitude1 = 0.0;
        double magnitude2 = 0.0;

        // Iterate through all dimensions
        for (int i = 0; i < vector1.length; i++) {

            // Calculate dot product
            dotProduct += (double) vector1[i] * vector2[i];

            // Calculate squared magnitude of vector1
            magnitude1 += (double) vector1[i] * vector1[i];

            // Calculate squared magnitude of vector2
            magnitude2 += (double) vector2[i] * vector2[i];
        }

        // Prevent division by zero
        if (magnitude1 == 0 || magnitude2 == 0) {

            throw new IllegalArgumentException(
                    "Cannot calculate similarity for zero vectors"
            );
        }

        // Calculate final cosine similarity
        return dotProduct /
                (Math.sqrt(magnitude1) * Math.sqrt(magnitude2));
    }
}