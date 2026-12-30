package com.dersommer.finradar.mcp.tools;

import static org.assertj.core.api.Assertions.assertThat;

import com.dersommer.finradar.mcp.dto.CnpjResponse;
import com.dersommer.finradar.mcp.dto.TaxasResponse;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Manual live smoke tests (cleaner alternative to a throwaway main() method).
 *
 * <p>Uses {@code @SpringBootTest} so it exercises your real {@code application.yml} URLs
 * and Spring-configured {@code RestClient}. Skipped during automated Maven builds so CI
 * stays offline; remove {@code @Disabled} or run a single method directly from IntelliJ.
 */
@SpringBootTest
class BrazilApisToolsLiveTest {

    @Autowired
    private BrazilApisTools brazilApisTools;

    @Test
    @Disabled("Manual live test — run directly from IntelliJ to hit live BrasilAPI")
    void shouldFetchLiveRatesFromBrasilApi() {
        List<TaxasResponse> rates = brazilApisTools.getBrazilRates();

        System.out.println("Live BrasilAPI rates: " + rates);
        assertThat(rates).isNotEmpty();
        assertThat(rates).allSatisfy(rate -> {
            assertThat(rate.nome()).isNotBlank();
            assertThat(rate.valor()).isNotNull();
        });
    }

    @Test
    @Disabled("Manual live test — run directly from IntelliJ to hit live BrasilAPI CNPJ")
    void shouldFetchLiveCnpjDetailsFromBrasilApi() {
        Optional<CnpjResponse> details = brazilApisTools.getCnpjDetails("00000000000191");

        System.out.println("Live BrasilAPI CNPJ: " + details);
        assertThat(details).isPresent();
        assertThat(details.orElseThrow().razaoSocial()).isNotBlank();
        assertThat(details.orElseThrow().razaoSocial()).isEqualTo("BANCO DO BRASIL SA");
        assertThat(details.orElseThrow().uf()).isEqualTo("DF");
    }
}
