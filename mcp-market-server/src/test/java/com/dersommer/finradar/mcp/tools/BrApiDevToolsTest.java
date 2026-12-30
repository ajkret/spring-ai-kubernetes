package com.dersommer.finradar.mcp.tools;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.dersommer.finradar.mcp.config.MarketApiProperties;
import com.dersommer.finradar.mcp.dto.B3AssetResponse;
import com.dersommer.finradar.mcp.dto.B3QuoteResponse;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.restclient.test.autoconfigure.RestClientTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.client.MockRestServiceServer;

@RestClientTest(BrApiDevTools.class)
@EnableConfigurationProperties(MarketApiProperties.class)
@TestPropertySource(properties = "market.br-api-dev.api-token=test-brapi-token")
class BrApiDevToolsTest {

    @Autowired
    private BrApiDevTools brApiDevTools;

    @Autowired
    private MockRestServiceServer mockServer;

    @Test
    void shouldFetchAndParseB3TickersWithBearerToken() {
        String sampleJson = """
                {
                  "results": [
                    {
                      "symbol": "PETR4",
                      "name": "PETROLEO BRASILEIRO S.A. PETROBRAS",
                      "longName": "Petroleo Brasileiro SA Pfd",
                      "assetType": "stock",
                      "subType": "stock",
                      "exchange": "B3",
                      "currency": "BRL",
                      "sector": "Energy Minerals",
                      "subsector": "Petróleo e Gás Integrado",
                      "isActive": true,
                      "logoUrl": "https://icons.brapi.dev/icons/PETR4.svg",
                      "quote": {
                        "lastPrice": 38.8,
                        "changePercent": -0.61,
                        "volume": 48951100,
                        "marketCap": 533247106105
                      }
                    },
                    {
                      "symbol": "NVDC34",
                      "name": "NVDC34",
                      "longName": "NVIDIA Corporation BDR",
                      "assetType": "bdr",
                      "subType": "bdr",
                      "exchange": "B3",
                      "currency": "BRL",
                      "sector": "Electronic Technology",
                      "subsector": null,
                      "isActive": true,
                      "logoUrl": "https://icons.brapi.dev/icons/NVDC34.svg",
                      "quote": {
                        "lastPrice": 14.36,
                        "changePercent": -0.69,
                        "volume": 9391692,
                        "marketCap": 16577520447838.934
                      }
                    },
                    {
                      "symbol": "FNAM11",
                      "name": "FNAM11",
                      "longName": "Fundo de Investimento da Amazonia Cotas",
                      "assetType": "fund",
                      "subType": "etf",
                      "exchange": "B3",
                      "currency": "BRL",
                      "sector": null,
                      "subsector": null,
                      "isActive": true,
                      "logoUrl": "https://icons.brapi.dev/icons/FNAM11.svg",
                      "quote": {
                        "lastPrice": 0.81,
                        "changePercent": 0,
                        "volume": 7175000,
                        "marketCap": null
                      }
                    }
                  ],
                  "indexes": [
                    { "symbol": "^BVSP", "name": "IBOVESPA", "exchange": "B3", "assetType": "index" }
                  ],
                  "facets": {
                    "sectors": ["Energy Minerals", "Electronic Technology"],
                    "subsectors": ["Petróleo e Gás Integrado"],
                    "assetTypes": ["stock", "fund", "bdr"],
                    "subTypes": ["stock", "etf", "bdr"]
                  },
                  "pagination": {
                    "page": 1,
                    "limit": 20,
                    "totalItems": 2319,
                    "totalPages": 116,
                    "hasNextPage": true
                  },
                  "requestedAt": "2026-12-16T17:02:17.809Z",
                  "took": 5
                }
                """;

        mockServer.expect(requestTo("https://brapi.dev/api/v2/tickers"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer test-brapi-token"))
                .andRespond(withSuccess(sampleJson, MediaType.APPLICATION_JSON));

        Optional<B3AssetResponse> response = brApiDevTools.getB3Tickers(null, null, null);

        mockServer.verify();
        assertThat(response).isPresent();
        B3AssetResponse body = response.orElseThrow();

        assertThat(body.took()).isEqualTo(5);
        assertThat(body.pagination().page()).isEqualTo(1);
        assertThat(body.pagination().totalItems()).isEqualTo(2319);
        assertThat(body.pagination().hasNextPage()).isTrue();

        assertThat(body.results()).hasSize(3);
        assertThat(body.results().get(0).symbol()).isEqualTo("PETR4");
        assertThat(body.results().get(0).quote().lastPrice()).isEqualTo(38.8);
        assertThat(body.results().get(1).quote().marketCap()).isEqualTo(16577520447838.934);
        assertThat(body.results().get(2).quote().marketCap()).isNull();

        assertThat(body.indexes()).hasSize(1);
        assertThat(body.indexes().getFirst().symbol()).isEqualTo("^BVSP");
        assertThat(body.facets().assetTypes()).containsExactly("stock", "fund", "bdr");
    }

    @Test
    void shouldForwardSearchAndPaginationQueryParams() {
        String sampleJson = """
                {
                  "results": [],
                  "indexes": [],
                  "facets": { "sectors": [], "subsectors": [], "assetTypes": [], "subTypes": [] },
                  "pagination": { "page": 2, "limit": 10, "totalItems": 12, "totalPages": 2, "hasNextPage": false },
                  "requestedAt": "2026-12-16T17:02:17.809Z",
                  "took": 2
                }
                """;

        mockServer.expect(requestTo("https://brapi.dev/api/v2/tickers?search=PETR&page=2&limit=10"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer test-brapi-token"))
                .andRespond(withSuccess(sampleJson, MediaType.APPLICATION_JSON));

        Optional<B3AssetResponse> response = brApiDevTools.getB3Tickers("PETR", 2, 10);

        mockServer.verify();
        assertThat(response).isPresent();
        assertThat(response.orElseThrow().pagination().page()).isEqualTo(2);
        assertThat(response.orElseThrow().pagination().hasNextPage()).isFalse();
    }

    @Test
    void shouldFetchAndParseB3QuoteWithBearerToken() {
        String sampleJson = """
                {
                  "results": [
                    {
                      "symbol": "PETR4",
                      "shortName": "PETR4",
                      "longName": "Petroleo Brasileiro SA Pfd",
                      "currency": "BRL",
                      "regularMarketPrice": 39.04,
                      "regularMarketDayHigh": 39.6,
                      "regularMarketDayLow": 38.86,
                      "regularMarketDayRange": "38.86 - 39.6",
                      "regularMarketChange": -0.51,
                      "regularMarketChangePercent": -1.29,
                      "regularMarketTime": "2026-12-15T21:00:00.000Z",
                      "marketCap": 533247106105,
                      "regularMarketVolume": 63693800,
                      "regularMarketPreviousClose": 39.55,
                      "regularMarketOpen": 39.37,
                      "fiftyTwoWeekRange": "29.53 - 59.79",
                      "fiftyTwoWeekLow": 29.53,
                      "fiftyTwoWeekHigh": 59.79,
                      "priceEarnings": 3.58,
                      "earningsPerShare": 10.89,
                      "logourl": "https://icons.brapi.dev/icons/PETR4.svg"
                    }
                  ],
                  "requestedAt": "2026-12-16T12:56:07.269Z",
                  "took": 1
                }
                """;

        mockServer.expect(requestTo("https://brapi.dev/api/quote/PETR4"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer test-brapi-token"))
                .andRespond(withSuccess(sampleJson, MediaType.APPLICATION_JSON));

        Optional<B3QuoteResponse> response = brApiDevTools.getB3Quote(" petr4 ");

        mockServer.verify();
        assertThat(response).isPresent();
        B3QuoteResponse body = response.orElseThrow();
        assertThat(body.took()).isEqualTo(1);
        assertThat(body.results()).hasSize(1);
        B3QuoteResponse.QuoteResult quote = body.results().getFirst();
        assertThat(quote.symbol()).isEqualTo("PETR4");
        assertThat(quote.currency()).isEqualTo("BRL");
        assertThat(quote.regularMarketPrice()).isEqualTo(39.04);
        assertThat(quote.regularMarketChangePercent()).isEqualTo(-1.29);
        assertThat(quote.regularMarketVolume()).isEqualTo(63693800L);
    }

    @Test
    void shouldReturnEmptyWhenTickerIsBlank() {
        Optional<B3QuoteResponse> response = brApiDevTools.getB3Quote("   ");

        assertThat(response).isEmpty();
    }
}
