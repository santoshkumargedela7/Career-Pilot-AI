package com.careerpilot.dto;

import java.util.UUID;

public record DocumentDeleteResponse(

        UUID documentId,

        int deletedChunks,

        String message

) {
}