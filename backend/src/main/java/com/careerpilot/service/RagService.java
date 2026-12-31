package com.careerpilot.service;

import com.careerpilot.dto.RagRequest;
import com.careerpilot.dto.RagResponse;
import com.careerpilot.dto.RagSource;
import com.careerpilot.dto.VectorSearchRequest;
import com.careerpilot.dto.VectorSearchResponse;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class RagService {

    private final VectorService vectorService;

    private final ChatClient chatClient;

    private static final String NO_INFORMATION = "No relevant information found in the knowledge base.";

    public RagService(VectorService vectorService, ChatClient.Builder builder) {

        this.vectorService = vectorService;
        this.chatClient = builder.build();
    }

    public RagResponse askQuestion(RagRequest request) {

        // STEP 1: Prepare search request
        VectorSearchRequest searchRequest = new VectorSearchRequest(request.question(), request.topK(), request.similarityThreshold(), request.documentId());

        // STEP 2: Retrieve matching document chunks
        List<VectorSearchResponse> documents = vectorService.searchDocuments(searchRequest);

        // STEP 3: Handle insufficient information
        if (documents.isEmpty()) {

            return new RagResponse(request.question(), NO_INFORMATION, 0, List.of());
        }

        // STEP 4: Build context
        String context = buildContext(documents);

        // STEP 5: Generate AI response
        String answer = generateAnswer(request.question(), context);

        // STEP 6: Prepare document references
        List<RagSource> sources = documents.stream()

                .map(document -> new RagSource(document.id(), document.documentId(), document.fileName(), document.chunkIndex(), document.source(), document.category(), document.content(), document.similarityScore()))

                .toList();

        // STEP 7: Return final response
        return new RagResponse(request.question(), answer, documents.size(), sources);
    }

    // Combine retrieved document chunks
    private String buildContext(List<VectorSearchResponse> documents) {

        return documents.stream()

                .map(document -> """
                        Reference ID: %s
                        File Name: %s
                        Chunk Number: %s
                        Category: %s
                        
                        Content:
                        %s
                        """.formatted(document.id(),

                        document.fileName() != null ? document.fileName() : document.source(),

                        document.chunkIndex() != null ? document.chunkIndex().toString() : "N/A",

                        document.category(),

                        document.content()))

                .collect(Collectors.joining("\n\n--------------------\n\n"));
    }

    // Generate context-aware AI response
    private String generateAnswer(String question, String context) {

        String answer = com.careerpilot.service.AiCalls.run(() -> chatClient.prompt()

                .system(com.careerpilot.config.Prompts.read("rag"))

                .user(user -> user.text("""
                                Retrieved Document Context:
                                
                                {context}
                                
                                User Question:
                                
                                {question}
                                
                                Generate an answer based on
                                the supplied document context.
                                """)

                        .param("context", context).param("question", question))

                .call()

                .content());

        if (answer == null || answer.isBlank()) {

            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Gemini returned an empty response");
        }

        return answer;
    }
}