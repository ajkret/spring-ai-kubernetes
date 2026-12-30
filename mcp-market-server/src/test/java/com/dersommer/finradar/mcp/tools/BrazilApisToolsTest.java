package com.dersommer.finradar.mcp.tools;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.dersommer.finradar.mcp.config.MarketApiProperties;
import com.dersommer.finradar.mcp.dto.CnpjResponse;
import com.dersommer.finradar.mcp.dto.TaxasResponse;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.restclient.test.autoconfigure.RestClientTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;

@RestClientTest(BrazilApisTools.class)
@EnableConfigurationProperties(MarketApiProperties.class)
class BrazilApisToolsTest {

    @Autowired
    private BrazilApisTools brazilApisTools;

    @Autowired
    private MockRestServiceServer mockServer;

    @Test
    void shouldFetchAndParseBrazilianRates() {
        String sampleJson = """
                [
                  { "nome": "Selic", "valor": 14.75 },
                  { "nome": "CDI",   "valor": 14.65 },
                  { "nome": "IPCA",  "valor": 4.87 }
                ]
                """;

        mockServer.expect(requestTo("https://brasilapi.com.br/api/taxas/v1"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(sampleJson, MediaType.APPLICATION_JSON));

        List<TaxasResponse> rates = brazilApisTools.getBrazilRates();

        mockServer.verify();
        assertThat(rates)
                .hasSize(3)
                .containsExactly(
                        new TaxasResponse("Selic", 14.75),
                        new TaxasResponse("CDI", 14.65),
                        new TaxasResponse("IPCA", 4.87));
    }

    @Test
    void shouldReturnEmptyListWhenApiReturnsEmptyArray() {
        mockServer.expect(requestTo("https://brasilapi.com.br/api/taxas/v1"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        List<TaxasResponse> rates = brazilApisTools.getBrazilRates();

        mockServer.verify();
        assertThat(rates).isEmpty();
    }

    @Test
    void shouldFetchAndParseCnpjDetails() {
        String cnpj = "00000000000191";
        String sampleJson = """
                {
                  "uf": "DF",
                  "cep": "70040912",
                  "cnpj": "00000000000191",
                  "municipio": "BRASILIA",
                  "razao_social": "BANCO DO BRASIL SA",
                  "nome_fantasia": "DIRECAO GERAL",
                  "capital_social": 120000000000.0,
                  "cnae_fiscal": 6422100,
                  "cnae_fiscal_descricao": "Bancos múltiplos, com carteira comercial",
                  "descricao_situacao_cadastral": "ATIVA",
                  "qsa": [
                    {
                      "nome_socio": "TARCIANA PAULA GOMES MEDEIROS",
                      "qualificacao_socio": "Presidente"
                    }
                  ],
                  "cnaes_secundarios": [
                    {
                      "codigo": 6499999,
                      "descricao": "Outras atividades de serviços financeiros não especificadas anteriormente"
                    }
                  ],
                  "regime_tributario": [
                    {
                      "ano": 2023,
                      "forma_de_tributacao": "LUCRO REAL",
                      "quantidade_de_escrituracoes": 1
                    }
                  ]
                }
                """;

        mockServer.expect(requestTo("https://brasilapi.com.br/api/cnpj/v1/" + cnpj))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(sampleJson, MediaType.APPLICATION_JSON));

        Optional<CnpjResponse> result = brazilApisTools.getCnpjDetails(cnpj);

        mockServer.verify();
        assertThat(result).isPresent();
        CnpjResponse details = result.orElseThrow();
        assertThat(details.cnpj()).isEqualTo(cnpj);
        assertThat(details.razaoSocial()).isEqualTo("BANCO DO BRASIL SA");
        assertThat(details.nomeFantasia()).isEqualTo("DIRECAO GERAL");
        assertThat(details.uf()).isEqualTo("DF");
        assertThat(details.municipio()).isEqualTo("BRASILIA");
        assertThat(details.descricaoSituacaoCadastral()).isEqualTo("ATIVA");
        assertThat(details.cnaeFiscal()).isEqualTo(6422100);
        assertThat(details.qsa()).hasSize(1);
        assertThat(details.qsa().getFirst().nomeSocio()).isEqualTo("TARCIANA PAULA GOMES MEDEIROS");
        assertThat(details.cnaesSecundarios()).hasSize(1);
        assertThat(details.regimeTributario()).hasSize(1);
        assertThat(details.regimeTributario().getFirst().formaDeTributacao()).isEqualTo("LUCRO REAL");
    }

    @Test
    void shouldReturnEmptyOptionalWhenCnpjBodyIsEmpty() {
        String cnpj = "00000000000191";

        mockServer.expect(requestTo("https://brasilapi.com.br/api/cnpj/v1/" + cnpj))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("", MediaType.APPLICATION_JSON));

        Optional<CnpjResponse> result = brazilApisTools.getCnpjDetails(cnpj);

        mockServer.verify();
        assertThat(result).isEmpty();
    }
}
