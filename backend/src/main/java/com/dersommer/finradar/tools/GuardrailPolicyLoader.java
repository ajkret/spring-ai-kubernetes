package com.dersommer.finradar.tools;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
public class GuardrailPolicyLoader {

    private static final Logger log = LoggerFactory.getLogger(GuardrailPolicyLoader.class);

    private final Path guardrailsDir;

    public GuardrailPolicyLoader(@Value("${app.guardrails.path:/data/guardrails}") String guardrailsPath) {
        this.guardrailsDir = Path.of(guardrailsPath);
    }

    public String loadPolicies() {
        if (!Files.isDirectory(guardrailsDir)) {
            log.warn("Guardrails directory does not exist: {}", guardrailsDir);
            return "";
        }

        // 1. try-with-resources closes the OS directory handle automatically
        try (Stream<Path> entries = Files.list(guardrailsDir)) {
            List<Path> policyFiles = entries
                    // 2. Skip subdirectories (like hidden K8s folders) and only keep real files
                    .filter(Files::isRegularFile)
                    // 3. Only load .md or .txt files (ignore .DS_Store, PDFs, temp files)
                    .filter(this::isPolicyFile)
                    // 4. Sort by filename so rule order is predictable (01-security.md before 02-cvm.md)
                    .sorted(Comparator.comparing(path -> path.getFileName().toString()))
                    .toList();

            return policyFiles.stream()
                    // 5. Read each file as UTF-8 text (explicit charset avoids Windows cp1252 issues!)
                    .map(this::readFileSafely)
                    .filter(content -> !content.isBlank())
                    // 6. Join all files with a blank line between them
                    .collect(Collectors.joining("\n\n"));
        } catch (IOException ex) {
            log.warn("Failed to list guardrail files in {}: {}", guardrailsDir, ex.getMessage());
            return "";
        }
    }

    private boolean isPolicyFile(Path path) {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        return name.endsWith(".md") || name.endsWith(".txt");
    }

    private String readFileSafely(Path path) {
        try {
            return Files.readString(path, StandardCharsets.UTF_8).trim();
        } catch (IOException ex) {
            log.warn("Failed to read guardrail file {}: {}", path, ex.getMessage());
            return "";
        }
    }
}