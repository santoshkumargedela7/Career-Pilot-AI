package com.careerpilot.dto;

import java.util.List;

public record RagResponse(

        String question,

        String answer,

        int documentsRetrieved,

        List<RagSource> sources

) {
}