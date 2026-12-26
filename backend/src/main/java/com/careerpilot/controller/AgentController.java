package com.careerpilot.controller;

import com.careerpilot.agent.CareerPilotAgent;
import com.careerpilot.dto.AgentRequest;
import com.careerpilot.dto.AgentResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/agent")
@Tag(name = "CareerPilot AI Agent", description = "AI Agent with Java Tool Calling")
public class AgentController {

    private final CareerPilotAgent careerPilotAgent;

    public AgentController(CareerPilotAgent careerPilotAgent) {

        this.careerPilotAgent = careerPilotAgent;
    }

    @PostMapping("/chat")
    @Operation(summary = "Chat with CareerPilot AI Agent")
    public ResponseEntity<AgentResponse> chat(@Valid @RequestBody AgentRequest request) {

        return ResponseEntity.ok(careerPilotAgent.chat(request));
    }
}