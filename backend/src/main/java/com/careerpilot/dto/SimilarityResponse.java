package com.careerpilot.dto;

public record SimilarityResponse(

        String text1,

        String text2,

        double similarityScore

) {
}