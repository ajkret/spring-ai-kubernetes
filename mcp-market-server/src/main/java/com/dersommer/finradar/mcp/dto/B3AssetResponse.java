package com.dersommer.finradar.mcp.dto;

import java.util.List;

public record B3AssetResponse(
        List<Asset> results,
        List<Index> indexes,
        Facets facets,
        Pagination pagination,
        String requestedAt,
        Integer took) {

    public record Asset(
            String symbol,
            String name,
            String longName,
            String assetType,
            String subType,
            String exchange,
            String currency,
            String sector,
            String subsector,
            Boolean isActive,
            String logoUrl,
            Quote quote) {
    }

    public record Quote(
            Double lastPrice,
            Double changePercent,
            Long volume,
            Double marketCap) {
    }

    public record Index(
            String symbol,
            String name,
            String exchange,
            String assetType) {
    }

    public record Facets(
            List<String> sectors,
            List<String> subsectors,
            List<String> assetTypes,
            List<String> subTypes) {
    }

    public record Pagination(
            Integer page,
            Integer limit,
            Integer totalItems,
            Integer totalPages,
            Boolean hasNextPage) {
    }
}
