
package com.copart.aiknowledge.service;

import jakarta.annotation.PostConstruct;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
public class KnowledgeBaseService {

    public record DocumentChunk(String source, String content) {}

    private final List<DocumentChunk> chunks = new ArrayList<>();

    @PostConstruct
    public void loadDocuments() throws IOException {

        PathMatchingResourcePatternResolver resolver =
                new PathMatchingResourcePatternResolver();

        Resource[] files = resolver.getResources(
                "classpath:knowledge-base/*.txt"
        );

        for (Resource file : files) {

            String content = new String(
                    file.getInputStream().readAllBytes(),
                    StandardCharsets.UTF_8
            );

            String[] paragraphs = content.split("\\R\\s*\\R");

            for (String paragraph : paragraphs) {
                if (!paragraph.isBlank()) {
                    chunks.add(new DocumentChunk(
                            file.getFilename(),
                            paragraph.trim()
                    ));
                }
            }
        }

        System.out.println("Knowledge-base files loaded: " + files.length);
        System.out.println("Total document chunks: " + chunks.size());
    }

    public List<DocumentChunk> getChunks() {
        return chunks;
    }
}
