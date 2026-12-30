package com.dersommer.finradar.mcp.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Strongly-typed configuration bound from the {@code market.*} section of {@code application.yml}.
 *
 * <p>Add nested records here as you wire up Frankfurter and CoinGecko (e.g. {@code Frankfurter}, {@code CoinGecko}).
 */
@ConfigurationProperties(prefix = "market")
public record MarketApiProperties(BrasilApi brasilApi, BrApiDev brApiDev) {

    public record BrasilApi(
            String baseUrl,
            String taxasUrl,
            String cnpjUrl) {
    }

    public record BrApiDev(
            String baseUrl,
            String quoteUrl,
            String tickersUrl,
            String apiToken) {
    }
}
