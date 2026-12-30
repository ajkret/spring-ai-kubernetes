package com.dersommer.finradar.mcp.tools;

import com.dersommer.finradar.mcp.config.MarketApiProperties;
import com.dersommer.finradar.mcp.dto.CnpjResponse;
import com.dersommer.finradar.mcp.dto.TaxasResponse;
import java.util.List;
import java.util.Optional;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class BrazilApisTools {

    private final RestClient client;
    private final MarketApiProperties.BrasilApi brasilApi;

    public BrazilApisTools(RestClient.Builder builder, MarketApiProperties properties) {
        this.brasilApi = properties.brasilApi();
        this.client = builder.baseUrl(brasilApi.baseUrl()).build();
    }

    @McpTool(name = "getBrazilRates",
            description = "Get Brazilian financial rates (SELIC, CDI, IPCA) from BrasilAPI Taxas endpoint")
    public List<TaxasResponse> getBrazilRates() {
        TaxasResponse[] rates = client.get()
                .uri(brasilApi.taxasUrl())
                .retrieve()
                .body(TaxasResponse[].class);

        return rates != null ? List.of(rates) : List.of();
    }

    @McpTool(name = "getCnpjDetails",
            description = "Get Brazilian company details from BrasilAPI CNPJ endpoint")
    public Optional<CnpjResponse> getCnpjDetails(
            @McpToolParam(description = "CNPJ number (14 digits, no punctuation)", required = true)
            String cnpj) {
        CnpjResponse details = client.get()
                .uri(brasilApi.cnpjUrl() + "/" + cnpj)
                .retrieve()
                .body(CnpjResponse.class);

        return details != null ? Optional.of(details) : Optional.empty();
    }
}
