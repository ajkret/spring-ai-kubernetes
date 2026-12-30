package com.dersommer.finradar;

import com.dersommer.finradar.service.KnowledgeBaseIngestionService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class FinRadarRagIngestor {

    public static void main(String[] args) {
        ConfigurableApplicationContext context = SpringApplication.run(FinRadarRagIngestor.class, args);
        int exitCode = SpringApplication.exit(context, () -> 0);
        System.exit(exitCode);
    }

    @Bean
    CommandLineRunner runIngestion(KnowledgeBaseIngestionService ingestionService) {
        return args -> ingestionService.ingestAllPdfs();
    }
}
