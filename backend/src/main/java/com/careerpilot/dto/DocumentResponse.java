package com.careerpilot.dto;

public record DocumentResponse(

        String fileName,

        String fileType,

        long fileSize,

        Integer  totalPages,

        int totalCharacters,

        String extractedText

) {
}