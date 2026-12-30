package com.dersommer.finradar.mcp.dto;

import java.util.List;

public record B3QuoteResponse(
        List<QuoteResult> results,
        String requestedAt,
        Integer took) {

    public record QuoteResult(
            String symbol,
            String shortName,
            String longName,
            String currency,
            Double regularMarketPrice,
            Double regularMarketDayHigh,
            Double regularMarketDayLow,
            String regularMarketDayRange,
            Double regularMarketChange,
            Double regularMarketChangePercent,
            String regularMarketTime,
            Double marketCap,
            Long regularMarketVolume,
            Double regularMarketPreviousClose,
            Double regularMarketOpen,
            String fiftyTwoWeekRange,
            Double fiftyTwoWeekLow,
            Double fiftyTwoWeekHigh,
            Double priceEarnings,
            Double earningsPerShare,
            String logourl) {
    }
}
