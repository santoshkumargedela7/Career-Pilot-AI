package com.careerpilot.tools;

import com.careerpilot.dto.DocumentSummaryResponse;
import com.careerpilot.service.DocumentManagementService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Component
public class DocumentTools implements CareerPilotTool {

    private static final Logger log = LoggerFactory.getLogger(DocumentTools.class);

    private final DocumentManagementService documentManagementService;

    // Constructor injection
    public DocumentTools(DocumentManagementService documentManagementService) {

        this.documentManagementService = documentManagementService;
    }

    // TOOL 1: Retrieve all uploaded documents
    @Tool(description = """
            Retrieve all uploaded documents and resumes.
            
            Use this tool when the user asks to:
            - List uploaded documents
            - Show available resumes
            - Count uploaded documents
            - Find document IDs
            - Find recently uploaded documents
            
            Returns document ID, filename, file type,
            total chunks and upload timestamp.
            """)
    public List<DocumentSummaryResponse> getUploadedDocuments() {

        com.careerpilot.service.AiCalls.countTool();
        log.info("TOOL CALLED: getUploadedDocuments");

        return documentManagementService.getAllDocuments();
    }

    // TOOL 2: Retrieve a specific document
    @Tool(description = """
            Retrieve metadata for a specific uploaded document
            using its document UUID.
            
            Use this tool when the user asks for the details
            of a particular document.
            
            If the document ID is unknown, first use
            getUploadedDocuments to identify it.
            
            Never invent a document ID.
            """)
    public Object getDocumentDetails(

            @ToolParam(description = "The UUID of the uploaded document") String documentId) {

        com.careerpilot.service.AiCalls.countTool();
        log.info("TOOL CALLED: getDocumentDetails");

        if (documentId == null || documentId.isBlank()) {
            return "Document ID is required.";
        }

        try {

            UUID uuid = UUID.fromString(documentId);

            return documentManagementService.getDocumentById(uuid);

        } catch (IllegalArgumentException exception) {

            return "Invalid document ID format.";

        } catch (ResponseStatusException exception) {

            if (exception.getStatusCode().value() == 404) {
                return "Document not found.";
            }

            throw exception;
        }
    }
}