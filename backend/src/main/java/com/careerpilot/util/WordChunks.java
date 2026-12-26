package com.careerpilot.util;

import com.careerpilot.dto.DocumentChunk;
import java.util.*;

public final class WordChunks {
    private WordChunks() {}
    public static List<DocumentChunk> split(String[] words, int chunkSize, int overlap) {
        if (chunkSize < 1 || overlap < 0 || overlap >= chunkSize)
            throw new IllegalArgumentException("Invalid chunk size or overlap");


        List<DocumentChunk> chunks = new ArrayList<>();

        // Calculate step size
        int stepSize = chunkSize - overlap;

        // Start chunk numbering from 1
        int chunkIndex = 1;

        for (int start = 0; start < words.length; start += stepSize) {

            // Calculate ending index
            int end = start + Math.min(chunkSize, words.length - start);

            // Extract words for current chunk
            String[] chunkWords = Arrays.copyOfRange(words, start, end);

            // Convert words back into a sentence
            String content = String.join(" ", chunkWords);

            // Create chunk DTO
            DocumentChunk chunk = new DocumentChunk(chunkIndex, start + 1, end, chunkWords.length, content);

            // Add chunk to list
            chunks.add(chunk);

            chunkIndex++;

            // Stop when all words are processed
            if (end == words.length) {
                break;
            }
        }

        return chunks;
    }
}