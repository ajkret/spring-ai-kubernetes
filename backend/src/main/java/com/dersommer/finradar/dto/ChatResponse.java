package com.dersommer.finradar.dto;

import java.time.Instant;

public record ChatResponse(
        String reply,
        String sessionId,
        String provider,
        boolean stubMode,
        boolean panelChanged,
        Instant timestamp) {
}
