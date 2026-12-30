package com.dersommer.finradar.controller;

import com.dersommer.finradar.dto.ChatRequest;
import com.dersommer.finradar.dto.ChatResponse;
import com.dersommer.finradar.service.AgentService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ChatController {

    private final AgentService agentService;

    public ChatController(AgentService agentService) {
        this.agentService = agentService;
    }

    @PostMapping("/chat")
    public ChatResponse chat(@RequestBody ChatRequest request) {
        return agentService.handleMessage(request);
    }
}
