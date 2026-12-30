package com.dersommer.finradar.service;

import com.dersommer.finradar.dto.ChatRequest;
import com.dersommer.finradar.dto.ChatResponse;

public interface AgentService {
    ChatResponse handleMessage(ChatRequest request);
}
