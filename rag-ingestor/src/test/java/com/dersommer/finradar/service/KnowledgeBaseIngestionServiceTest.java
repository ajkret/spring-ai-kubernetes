package com.dersommer.finradar.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;

class KnowledgeBaseIngestionServiceTest {

    private ResourcePatternResolver resourceResolver;
    private VectorStore vectorStore;
    private KnowledgeBaseIngestionService ingestionService;

    @BeforeEach
    void setUp() {
        resourceResolver = new PathMatchingResourcePatternResolver();
        vectorStore = mock(VectorStore.class);
        ingestionService = new KnowledgeBaseIngestionService(
                resourceResolver,
                vectorStore,
                "classpath*:docs/*.pdf");
    }

    @Test
    void shouldReadAndSplitRealBrapiRestrictionsPdf() {
        List<Document> chunks = ingestionService.ingestPdf("classpath:docs/BrDev.API-Restrictions.pdf");

        assertThat(chunks).isNotEmpty();
        assertThat(chunks).anySatisfy(doc -> assertThat(doc.getText()).contains("PETR4"));
        assertThat(chunks).anySatisfy(doc -> assertThat(doc.getText()).contains("MXRF11"));
        assertThat(chunks).anySatisfy(doc -> assertThat(doc.getText()).contains("Plano Grátis"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldDeleteOldChunksBeforeAddingNewOnesIdempotently() {
        ingestionService.ingestAllPdfs();

        ArgumentCaptor<List<Document>> chunksCaptor = ArgumentCaptor.forClass(List.class);
        InOrder order = inOrder(vectorStore);
        order.verify(vectorStore).delete("source == 'BrDev.API-Restrictions.pdf'");
        order.verify(vectorStore).add(chunksCaptor.capture());

        List<Document> storedChunks = chunksCaptor.getValue();
        assertThat(storedChunks).isNotEmpty();
        assertThat(storedChunks).allSatisfy(chunk -> {
            assertThat(chunk.getMetadata().get("source")).isEqualTo("BrDev.API-Restrictions.pdf");
            assertThat(chunk.getMetadata().get("docType")).isEqualTo("api-rules");
            assertThat(chunk.getText()).isNotBlank();
        });
    }

    @Test
    void shouldThrowWhenPdfDoesNotExist() {
        assertThatThrownBy(() -> ingestionService.ingestPdf("classpath:docs/does-not-exist.pdf"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("does not exist");
    }

    @Test
    void shouldThrowWhenTransformPagesInputIsNullOrEmpty() {
        assertThatThrownBy(() -> ingestionService.transformChunkEnrich(null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ingestionService.transformChunkEnrich(List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
