package com.careerpilot.tools;

import com.careerpilot.service.RetrievalService;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.*;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
@Slf4j
public class ResumeTools implements CareerPilotTool {
    private final RetrievalService retrieval;

    public ResumeTools(RetrievalService retrieval) {
        this.retrieval = retrieval;
    }

    @Tool(description = "Retrieve evidence for questions about skills, projects or experience in one resume. Find its UUID using getUploadedDocuments first if unknown.")
    public Object searchResume(@ToolParam(description = "Upload UUID") String documentId,
                               @ToolParam(description = "Resume search question") String question) {
        com.careerpilot.service.AiCalls.countTool();
        log.info("TOOL CALLED: searchResume");
        if (documentId == null || question == null || question.isBlank() || question.length() > 2000)
            return "Supply a document UUID and a question up to 2000 characters.";
        UUID id;
        try {
            id = UUID.fromString(documentId);
        } catch (IllegalArgumentException ex) {
            return "Invalid UUID";
        }
        try {
            var passages = retrieval.retrieve(id, question);
            return passages.isEmpty() ? "No matching passages" : passages;
        } catch (ResponseStatusException ex) {
            if (ex.getStatusCode().value() == 404) return "Document not found";
            throw ex;
        }
    }
}
