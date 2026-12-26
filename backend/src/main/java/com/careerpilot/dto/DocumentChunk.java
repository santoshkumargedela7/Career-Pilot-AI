package com.careerpilot.dto;

public record DocumentChunk(

        int chunkIndex,

        int startWord,

        int endWord,

        int wordCount,

        String content

) {
}