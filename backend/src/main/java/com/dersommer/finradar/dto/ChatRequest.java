package com.dersommer.finradar.dto;

public record ChatRequest(
        String message,
        String sessionId) {
}
