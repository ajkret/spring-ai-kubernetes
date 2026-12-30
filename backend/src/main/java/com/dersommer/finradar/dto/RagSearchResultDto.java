package com.dersommer.finradar.dto;

import java.util.Map;

public record RagSearchResultDto(
        String id,
        Double score,
        String source,
        Object pageNumber,
        String text,
        Map<String, Object> metadata) {
}
