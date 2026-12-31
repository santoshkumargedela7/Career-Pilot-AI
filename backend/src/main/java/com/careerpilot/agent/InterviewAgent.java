package com.careerpilot.agent;

import com.careerpilot.dto.InterviewRequest;
import com.careerpilot.dto.InterviewResponse;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class InterviewAgent {

    private final ChatClient chatClient;

    public InterviewAgent(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    public String generateQuestion(String topic, int count) {

        return com.careerpilot.service.AiCalls.run(() -> chatClient.prompt()

                .system(com.careerpilot.config.Prompts.read("interview-text"))

                .user(user -> user
                        .text("""
                                Generate {count} interview questions
                                with detailed answers on {topic}.
                                """)
                        .param("count", count)
                        .param("topic", topic))

                .call()

                .content());
    }

    public InterviewResponse generateInterview(InterviewRequest request){
        InterviewResponse response = com.careerpilot.service.AiCalls.run(() -> chatClient.prompt()
                .system(com.careerpilot.config.Prompts.read("interview-json"))

                .user(user -> user
                        .text("""
                                Topic: {topic}
                                Experience: {experience} years
                                Question count: {count}
                                Difficulty: {difficulty}
                                """)
                        .param("topic", request.topic())
                        .param("experience", request.experience())
                        .param("count", request.questionCount())
                        .param("difficulty", request.difficulty()))

                .call()

                .entity(InterviewResponse.class));

        if (response == null || response.questions() == null) {
            throw new IllegalStateException(
                    "AI returned an empty interview response");
        }

        return response;
    }
    }


