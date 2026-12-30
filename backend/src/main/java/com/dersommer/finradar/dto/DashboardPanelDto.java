package com.dersommer.finradar.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record DashboardPanelDto(
        Long id,
        String symbol,
        String displayName,
        String category,
        String sourceApi,
        String unit,
        BigDecimal latestValue,
        BigDecimal change24h,
        Instant lastUpdatedAt,
        List<RatePointDto> history) {
}
