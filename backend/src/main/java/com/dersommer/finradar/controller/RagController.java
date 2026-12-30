package com.dersommer.finradar.controller;

import com.dersommer.finradar.dto.RagSearchResultDto;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Inspection endpoint for debugging pgvector RAG retrieval independently of the LLM.
 *
 * <p>Example: {@code GET /rag/search?q=Which+FIIs+work+without+an+API+key&topK=4&threshold=0.4}
 */
@RestController
public class RagController {

    private final Optional<VectorStore> vectorStore;

    public RagController(Optional<VectorStore> vectorStore) {
        this.vectorStore = vectorStore;
    }

    @GetMapping("/rag/search")
    public List<RagSearchResultDto> search(
            @RequestParam("q") String query,
            @RequestParam(defaultValue = "4") int topK,
            @RequestParam(defaultValue = "0.4") double threshold) {
        if (query == null || query.isBlank() || vectorStore.isEmpty()) {
            return List.of();
        }

        int boundedTopK = Math.max(1, Math.min(topK, 20));
        SearchRequest request = SearchRequest.builder()
                .query(query.trim())
                .topK(boundedTopK)
                .similarityThreshold(threshold)
                .build();

        List<Document> matches = vectorStore.get().similaritySearch(request);
        if (matches == null) {
            return List.of();
        }

        return matches.stream()
                .map(doc -> {
                    Map<String, Object> meta = doc.getMetadata();
                    String source = meta != null && meta.get("source") != null
                            ? String.valueOf(meta.get("source"))
                            : null;
                    Object pageNumber = meta != null ? meta.get("page_number") : null;
                    return new RagSearchResultDto(
                            doc.getId(),
                            doc.getScore(),
                            source,
                            pageNumber,
                            doc.getText(),
                            meta);
                })
                .toList();
    }
}
