package com.dersommer.finradar.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record RatePointDto(
        BigDecimal value,
        BigDecimal change24h,
        Instant recordedAt) {
}
