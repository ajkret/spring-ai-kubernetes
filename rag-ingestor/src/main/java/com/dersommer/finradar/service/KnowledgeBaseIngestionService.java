package com.dersommer.finradar.service;

import org.springframework.ai.document.Document;
import org.springframework.ai.reader.ExtractedTextFormatter;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.reader.pdf.config.PdfDocumentReaderConfig;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Objects;

@Service
public class KnowledgeBaseIngestionService {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeBaseIngestionService.class);

    private final ResourcePatternResolver resourceResolver;
    private final VectorStore vectorStore;
    private final String pdfPattern;
    private final PdfDocumentReaderConfig pdfReaderConfig;

    public KnowledgeBaseIngestionService(
            ResourcePatternResolver resourceResolver,
            VectorStore vectorStore,
            @Value("${app.rag.pdf-pattern:file:/data/pdfs/*.pdf}") String pdfPattern) {
        this.resourceResolver = resourceResolver;
        this.vectorStore = vectorStore;
        this.pdfPattern = pdfPattern;
        this.pdfReaderConfig = PdfDocumentReaderConfig.builder()
                .withPageTopMargin(0)
                .withPageExtractedTextFormatter(ExtractedTextFormatter.builder()
                        .withLeftAlignment(true)
                        .withNumberOfTopTextLinesToDelete(0)
                        .build())
                .withPagesPerDocument(1)
                .build();
    }

    public List<Document> ingestPdf(String pdfFilePath) {
        log.info("Ingesting PDF: {}", pdfFilePath);
        Resource pdf = resourceResolver.getResource(pdfFilePath);
        List<Document> chunks = readAndSplit(pdf, pdfFilePath);
        log.info("Ingested PDF '{}' with {} chunk(s)", pdfFilePath, chunks.size());
        return chunks;
    }

    public void ingestAllPdfs() {
        final Resource[] pdfs;
        try {
            pdfs = resourceResolver.getResources(pdfPattern);
        } catch (IOException e) {
            log.error("Failed to locate PDFs matching {}", pdfPattern, e);
            throw new UncheckedIOException("Failed to locate PDFs matching " + pdfPattern, e);
        }

        log.info("Found {} PDF(s) matching {}", pdfs.length, pdfPattern);
        int ingestedCount = 0;
        for (Resource pdf : pdfs) {
            String filename = Objects.requireNonNullElse(pdf.getFilename(), pdf.getDescription());
            log.info("Ingesting PDF: {}", filename);
            try {
                List<Document> chunks = readAndSplit(pdf, filename);
                chunks.forEach(document -> {
                    document.getMetadata().put("source", filename);
                    document.getMetadata().put("docType", "api-rules");
                });

                vectorStore.delete("source == '" + filename.replace("'", "\\'") + "'");
                vectorStore.add(chunks);
                ingestedCount++;
                log.info("Ingested PDF '{}' with {} chunk(s)", filename, chunks.size());
            } catch (RuntimeException e) {
                log.error("Failed to ingest PDF '{}' into the vector store", filename, e);
                throw e;
            }
        }
        log.info("PDF ingestion completed: {} of {} PDF(s) ingested", ingestedCount, pdfs.length);
    }

    /**
     * Use spring AI TokenTextSplitter to split the given list of pages into smaller chunks, enriching them with metadata.
     * @param pages List of Spring AI {@link Document} objects representing the pages to be split into chunks
     * @return List of Spring AI {@link Document} objects representing the enriched chunks of text extracted from the pages
     * @throws IllegalArgumentException if the input list of pages is null or empty
     */
    public List<Document> transformChunkEnrich(List<Document> pages) {
        if (pages == null || pages.isEmpty()) {
            throw new IllegalArgumentException("Input list of pages is null or empty");
        }
        // Clean PDFBox justified-text spacing artifacts (e.g. "Plano   Grátis") before chunking
        // so TokenTextSplitter doesn't waste tokens on padding spaces and embeddings stay crisp.
        List<Document> cleanedPages = pages.stream()
                .map(page -> {
                    String normalized = Objects.requireNonNullElse(page.getText(), "")
                            .replaceAll("[ \\t]{2,}", " ")
                            .replaceAll("\\n{3,}", "\n\n")
                            .trim();
                    return page.mutate().text(normalized).build();
                })
                .toList();

        TokenTextSplitter splitter = TokenTextSplitter.builder()
                .withChunkSize(350)
                .withChunkOverlap(60)
                .withKeepSeparator(true)
                .build();
        List<Document> chunks = splitter.apply(cleanedPages);
        log.debug("Split {} page(s) into {} chunk(s)", pages.size(), chunks.size());
        return chunks;
    }

    /**
     * Read a single PDF resource, split it into pages, and transform/enrich the pages into chunks.
     * @param pdf the PDF resource to read
     * @param source PDF source description (filename or path) for logging and metadata
     * @return List of Spring AI {@link Document} objects representing the enriched chunks of text extracted from the PDF
     */
    private List<Document> readAndSplit(Resource pdf, String source) {
        if (!pdf.exists() || !pdf.isReadable()) {
            log.warn("PDF resource does not exist or is not readable: {}", source);
            throw new IllegalArgumentException("PDF resource does not exist or is not readable: " + source);
        }

        try {
            PagePdfDocumentReader reader = new PagePdfDocumentReader(pdf, pdfReaderConfig);
            List<Document> pages = reader.read();
            log.debug("Read {} page(s) from PDF '{}'", pages.size(), source);
            return transformChunkEnrich(pages);
        } catch (RuntimeException e) {
            log.error("Failed to read and split PDF: {}", source, e);
            throw new IllegalStateException("Failed to ingest PDF: " + source, e);
        }
    }
}
