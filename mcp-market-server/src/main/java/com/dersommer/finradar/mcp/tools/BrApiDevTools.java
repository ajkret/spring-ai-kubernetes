package com.dersommer.finradar.mcp.tools;

import com.dersommer.finradar.mcp.config.MarketApiProperties;
import com.dersommer.finradar.mcp.dto.B3AssetResponse;
import com.dersommer.finradar.mcp.dto.B3QuoteResponse;
import java.util.Locale;
import java.util.Optional;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/**
 * MCP tools backed by {@code brapi.dev} (B3 tickers catalog and live single-ticker quotes).
 */
@Service
public class BrApiDevTools {

    private final RestClient client;
    private final MarketApiProperties.BrApiDev brApiDev;

    public BrApiDevTools(RestClient.Builder builder, MarketApiProperties properties) {
        this.brApiDev = properties.brApiDev();

        RestClient.Builder configured = builder.baseUrl(brApiDev.baseUrl());
        if (brApiDev.apiToken() != null && !brApiDev.apiToken().isBlank()) {
            configured.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + brApiDev.apiToken().trim());
        }
        this.client = configured.build();
    }

    @McpTool(name = "getB3Tickers",
            description = "Search or list paginated Brazilian B3 stocks, FIIs, ETFs, BDRs, and indexes from brapi.dev")
    public Optional<B3AssetResponse> getB3Tickers(
            @McpToolParam(description = "Optional ticker or company search query (e.g. PETR, VALE, BBAS)", required = false)
            String search,
            @McpToolParam(description = "Optional page number starting at 1", required = false)
            Integer page,
            @McpToolParam(description = "Optional number of items per page (default 20)", required = false)
            Integer limit) {
        B3AssetResponse response = client.get()
                .uri(uriBuilder -> uriBuilder
                        .path(brApiDev.tickersUrl())
                        .queryParamIfPresent("search", Optional.ofNullable(search).map(String::trim).filter(s -> !s.isEmpty()))
                        .queryParamIfPresent("page", Optional.ofNullable(page))
                        .queryParamIfPresent("limit", Optional.ofNullable(limit))
                        .build())
                .retrieve()
                .body(B3AssetResponse.class);

        return Optional.ofNullable(response);
    }

    @McpTool(name = "getB3Quote",
            description = "Get live B3 stock quote and market details for a single ticker (e.g. PETR4) from brapi.dev")
    public Optional<B3QuoteResponse> getB3Quote(
            @McpToolParam(description = "B3 ticker symbol, e.g. PETR4, VALE3, ITUB4, MGLU3")
            String ticker) {
        if (ticker == null || ticker.isBlank()) {
            return Optional.empty();
        }
        String normalized = ticker.trim().toUpperCase(Locale.ROOT);
        B3QuoteResponse response = client.get()
                .uri(brApiDev.quoteUrl() + "/{ticker}", normalized)
                .retrieve()
                .body(B3QuoteResponse.class);

        return Optional.ofNullable(response);
    }
}
