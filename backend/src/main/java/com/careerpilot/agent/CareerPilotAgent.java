package com.careerpilot.agent;

import com.careerpilot.config.Prompts;
import com.careerpilot.dto.AgentRequest;
import com.careerpilot.dto.AgentResponse;
import com.careerpilot.tools.CareerPilotTool;
import java.util.List;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CareerPilotAgent {
    private final ChatClient client;
    private final Object[] tools;
    private final String instructions = Prompts.read("agent");

    public CareerPilotAgent(ChatClient.Builder builder, List<CareerPilotTool> registered) {
        client = builder.build();
        tools = registered.toArray();
    }

    public AgentResponse chat(AgentRequest request) {
        String answer = com.careerpilot.service.AiCalls.run(() -> client.prompt().system(instructions)
                .user(request.message()).tools(tools).call().content());
        if (answer == null || answer.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Empty agent response");
        }
        return new AgentResponse(request.message(), answer);
    }
}
