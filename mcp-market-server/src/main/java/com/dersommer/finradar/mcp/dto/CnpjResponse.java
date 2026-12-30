package com.dersommer.finradar.mcp.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record CnpjResponse(
        String uf,
        String cep,
        List<Socio> qsa,
        String cnpj,
        String pais,
        String email,
        String porte,
        String bairro,
        String numero,
        @JsonProperty("ddd_fax") String dddFax,
        String municipio,
        String logradouro,
        @JsonProperty("cnae_fiscal") Integer cnaeFiscal,
        @JsonProperty("codigo_pais") Integer codigoPais,
        String complemento,
        @JsonProperty("codigo_porte") Integer codigoPorte,
        @JsonProperty("razao_social") String razaoSocial,
        @JsonProperty("nome_fantasia") String nomeFantasia,
        @JsonProperty("capital_social") Double capitalSocial,
        @JsonProperty("ddd_telefone_1") String dddTelefone1,
        @JsonProperty("ddd_telefone_2") String dddTelefone2,
        @JsonProperty("opcao_pelo_mei") Boolean opcaoPeloMei,
        @JsonProperty("descricao_porte") String descricaoPorte,
        @JsonProperty("codigo_municipio") Integer codigoMunicipio,
        @JsonProperty("cnaes_secundarios") List<CnaeSecundario> cnaesSecundarios,
        @JsonProperty("natureza_juridica") String naturezaJuridica,
        @JsonProperty("regime_tributario") List<RegimeTributario> regimeTributario,
        @JsonProperty("situacao_especial") String situacaoEspecial,
        @JsonProperty("opcao_pelo_simples") Boolean opcaoPeloSimples,
        @JsonProperty("situacao_cadastral") Integer situacaoCadastral,
        @JsonProperty("data_opcao_pelo_mei") String dataOpcaoPeloMei,
        @JsonProperty("data_exclusao_do_mei") String dataExclusaoDoMei,
        @JsonProperty("cnae_fiscal_descricao") String cnaeFiscalDescricao,
        @JsonProperty("codigo_municipio_ibge") Integer codigoMunicipioIbge,
        @JsonProperty("data_inicio_atividade") String dataInicioAtividade,
        @JsonProperty("data_situacao_especial") String dataSituacaoEspecial,
        @JsonProperty("data_opcao_pelo_simples") String dataOpcaoPeloSimples,
        @JsonProperty("data_situacao_cadastral") String dataSituacaoCadastral,
        @JsonProperty("nome_cidade_no_exterior") String nomeCidadeNoExterior,
        @JsonProperty("codigo_natureza_juridica") Integer codigoNaturezaJuridica,
        @JsonProperty("data_exclusao_do_simples") String dataExclusaoDoSimples,
        @JsonProperty("motivo_situacao_cadastral") Integer motivoSituacaoCadastral,
        @JsonProperty("ente_federativo_responsavel") String enteFederativoResponsavel,
        @JsonProperty("identificador_matriz_filial") Integer identificadorMatrizFilial,
        @JsonProperty("qualificacao_do_responsavel") Integer qualificacaoDoResponsavel,
        @JsonProperty("descricao_situacao_cadastral") String descricaoSituacaoCadastral,
        @JsonProperty("descricao_tipo_de_logradouro") String descricaoTipoDeLogradouro,
        @JsonProperty("descricao_motivo_situacao_cadastral") String descricaoMotivoSituacaoCadastral,
        @JsonProperty("descricao_identificador_matriz_filial") String descricaoIdentificadorMatrizFilial) {

    public record Socio(
            String pais,
            @JsonProperty("nome_socio") String nomeSocio,
            @JsonProperty("codigo_pais") Integer codigoPais,
            @JsonProperty("faixa_etaria") String faixaEtaria,
            @JsonProperty("cnpj_cpf_do_socio") String cnpjCpfDoSocio,
            @JsonProperty("qualificacao_socio") String qualificacaoSocio,
            @JsonProperty("codigo_faixa_etaria") Integer codigoFaixaEtaria,
            @JsonProperty("data_entrada_sociedade") String dataEntradaSociedade,
            @JsonProperty("identificador_de_socio") Integer identificadorDeSocio,
            @JsonProperty("cpf_representante_legal") String cpfRepresentanteLegal,
            @JsonProperty("nome_representante_legal") String nomeRepresentanteLegal,
            @JsonProperty("codigo_qualificacao_socio") Integer codigoQualificacaoSocio,
            @JsonProperty("qualificacao_representante_legal") String qualificacaoRepresentanteLegal,
            @JsonProperty("codigo_qualificacao_representante_legal") Integer codigoQualificacaoRepresentanteLegal) {
    }

    public record CnaeSecundario(Integer codigo, String descricao) {
    }

    public record RegimeTributario(
            Integer ano,
            @JsonProperty("cnpj_da_scp") String cnpjDaScp,
            @JsonProperty("forma_de_tributacao") String formaDeTributacao,
            @JsonProperty("quantidade_de_escrituracoes") Integer quantidadeDeEscrituracoes) {
    }
}

