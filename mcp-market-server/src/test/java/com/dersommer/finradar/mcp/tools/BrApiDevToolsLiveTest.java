package com.dersommer.finradar.mcp.tools;

import static org.assertj.core.api.Assertions.assertThat;

import com.dersommer.finradar.mcp.dto.B3AssetResponse;
import com.dersommer.finradar.mcp.dto.B3QuoteResponse;
import java.util.Optional;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Manual live smoke test for brapi.dev.
 *
 * <p>Requires {@code BRAPI_API_TOKEN} in your IntelliJ Run Configuration (or environment).
 * Skipped during automated Maven builds so CI stays offline.
 */
@SpringBootTest
class BrApiDevToolsLiveTest {

    @Autowired
    private BrApiDevTools brApiDevTools;

    @Test
    @Disabled("Manual live test — run directly from IntelliJ with BRAPI_API_TOKEN set")
    void shouldFetchLiveB3TickersFromBrApiDev() {
        Optional<B3AssetResponse> response = brApiDevTools.getB3Tickers(null, 1, 5);

        assertThat(response).isPresent();
        B3AssetResponse body = response.orElseThrow();
        System.out.println("Pagination: " + body.pagination());
        body.results().forEach(asset -> System.out.println(
                "  " + asset.symbol() + " | " + asset.name() + " | " + asset.quote()));

        assertThat(body.results()).isNotEmpty();
        assertThat(body.pagination().totalItems()).isGreaterThan(0);
    }

    @Test
    @Disabled("Manual live test — run directly from IntelliJ with BRAPI_API_TOKEN set")
    void shouldFetchLiveB3QuoteFromBrApiDev() {
        Optional<B3QuoteResponse> response = brApiDevTools.getB3Quote("PETR4");

        assertThat(response).isPresent();
        B3QuoteResponse body = response.orElseThrow();
        System.out.println("Live brapi.dev quote: " + body.results());
        assertThat(body.results()).hasSize(1);
        assertThat(body.results().getFirst().symbol()).isEqualTo("PETR4");
        assertThat(body.results().getFirst().regularMarketPrice()).isPositive();
    }
}
