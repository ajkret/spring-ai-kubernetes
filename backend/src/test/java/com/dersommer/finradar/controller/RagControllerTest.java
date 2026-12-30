package com.dersommer.finradar.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.dersommer.finradar.dto.RagSearchResultDto;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

class RagControllerTest {

    @Test
    void shouldReturnMatchingChunksWithMetadataAndScore() {
        VectorStore vectorStore = mock(VectorStore.class);
        Document doc = Document.builder()
                .id("chunk-1")
                .text("FIIs: MXRF11 e HGLG11 estão disponíveis para teste público.")
                .metadata(Map.of("source", "BrDev.API-Restrictions.pdf", "page_number", 2))
                .score(0.82)
                .build();

        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of(doc));

        RagController controller = new RagController(Optional.of(vectorStore));
        List<RagSearchResultDto> results = controller.search("Which FIIs work without an API key?", 4, 0.45);

        ArgumentCaptor<SearchRequest> captor = ArgumentCaptor.forClass(SearchRequest.class);
        verify(vectorStore).similaritySearch(captor.capture());
        assertThat(captor.getValue().getQuery()).isEqualTo("Which FIIs work without an API key?");
        assertThat(captor.getValue().getTopK()).isEqualTo(4);
        assertThat(captor.getValue().getSimilarityThreshold()).isEqualTo(0.45);

        assertThat(results).hasSize(1);
        RagSearchResultDto first = results.getFirst();
        assertThat(first.id()).isEqualTo("chunk-1");
        assertThat(first.score()).isEqualTo(0.82);
        assertThat(first.source()).isEqualTo("BrDev.API-Restrictions.pdf");
        assertThat(first.pageNumber()).isEqualTo(2);
        assertThat(first.text()).contains("MXRF11");
    }

    @Test
    void shouldReturnEmptyListWhenQueryIsBlankOrStoreMissing() {
        RagController emptyStoreController = new RagController(Optional.empty());
        assertThat(emptyStoreController.search("PETR4", 4, 0.4)).isEmpty();

        RagController controller = new RagController(Optional.of(mock(VectorStore.class)));
        assertThat(controller.search("   ", 4, 0.4)).isEmpty();
    }
}
