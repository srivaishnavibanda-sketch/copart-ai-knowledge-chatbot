
package com.copart.aiknowledge.service;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class RetrievalService {

    private final KnowledgeBaseService knowledgeBaseService;
    private final EmbeddingModel embeddingModel;

    @Value("${chat.max-context-chunks:5}")
    private int maxContextChunks = 5;

    @Value("${chat.min-similarity:0.55}")
    private double minSimilarity = 0.55;

    private volatile List<EmbeddedChunk> embeddedChunks;

    private static final Set<String> STOP_WORDS = Set.of(
            "a", "an", "the", "is", "are", "was", "were",
            "what", "how", "when", "where", "which", "who",
            "does", "do", "did", "can", "could", "would",
            "should", "will", "may", "might", "must",
            "i", "we", "they", "he", "she", "it",
            "and", "or", "but", "of", "for", "to",
            "in", "on", "at", "by", "with", "from",
            "about", "that", "this", "these", "those",
            "be", "been", "being", "have", "has", "had",
            "their", "them", "our", "your", "my",
            "please", "tell", "me", "explain",
            "need", "according"
    );

    private static final Set<String> NUMBER_WORDS = Set.of(
            "zero", "one", "two", "three", "four", "five",
            "six", "seven", "eight", "nine", "ten",
            "eleven", "twelve", "thirteen", "fourteen",
            "fifteen", "sixteen", "seventeen", "eighteen",
            "nineteen", "twenty", "thirty", "forty",
            "fifty", "sixty", "seventy", "eighty",
            "ninety", "hundred", "thousand"
    );

    public RetrievalService(
            KnowledgeBaseService knowledgeBaseService,
            EmbeddingModel embeddingModel) {

        this.knowledgeBaseService = knowledgeBaseService;
        this.embeddingModel = embeddingModel;
    }

    public List<KnowledgeBaseService.DocumentChunk> retrieve(
            String question) {

        if (question == null || question.isBlank()) {
            return List.of();
        }

        float[] questionVector = embeddingModel.embed(question);

        Set<String> questionKeywords = extractKeywords(question);

        boolean quantityQuestion = isQuantityQuestion(question);
        boolean employeeCountQuestion = isEmployeeCountQuestion(question);

        return getEmbeddedChunks().stream()
                .map(item -> {

                    double semanticScore = calculateSimilarity(
                            questionVector,
                            item.vector()
                    );

                    double keywordScore = calculateKeywordScore(
                            questionKeywords,
                            item.chunk().content()
                    );

                    double combinedScore =
                            (semanticScore * 0.7)
                                    + (keywordScore * 0.3);

                    return new ScoredChunk(
                            item.chunk(),
                            semanticScore,
                            keywordScore,
                            combinedScore
                    );
                })
                .filter(item ->
                        item.semanticScore() >= minSimilarity
                                || item.keywordScore() >= 0.35
                )
                .filter(item ->
                        !quantityQuestion
                                || containsNumericEvidence(
                                item.chunk().content()
                        )
                )
                .filter(item ->
                        !employeeCountQuestion
                                || containsEmployeeCountEvidence(
                                item.chunk().content()
                        )
                )
                .sorted(Comparator.comparingDouble(
                        ScoredChunk::combinedScore
                ).reversed())
                .limit(Math.max(1, maxContextChunks))
                .map(ScoredChunk::chunk)
                .toList();
    }

    private boolean isQuantityQuestion(String question) {

        String normalized = question.toLowerCase(Locale.ROOT);

        return normalized.matches(
                "(?s).*\\b(how many|how much|number of|count of|headcount)\\b.*"
        );
    }

    private boolean isEmployeeCountQuestion(String question) {

        String normalized = question.toLowerCase(Locale.ROOT);

        boolean asksForCount = normalized.matches(
                "(?s).*(how many|number of|count of|headcount).*"
        );

        boolean mentionsEmployees = normalized.matches(
                "(?s).*(employee|employees|staff|workforce|headcount).*"
        );

        return asksForCount && mentionsEmployees;
    }

    private boolean containsEmployeeCountEvidence(String documentText) {

        String normalized = documentText.toLowerCase(Locale.ROOT);

        boolean mentionsHeadcount = normalized.matches(
                "(?s).*(total employees|number of employees|employee count|headcount|total staff|workforce size|staff count).*"
        );

        boolean containsNumber = normalized.matches(
                "(?s).*\\b\\d+(?:[.,]\\d+)?\\b.*"
        ) || extractKeywords(normalized).stream()
                .anyMatch(NUMBER_WORDS::contains);

        return mentionsHeadcount && containsNumber;
    }

    private boolean containsNumericEvidence(String documentText) {

        boolean containsDigit = documentText.matches(
                "(?s).*\\b\\d+(?:[.,]\\d+)?\\b.*"
        );

        if (containsDigit) {
            return true;
        }

        Set<String> documentWords = extractKeywords(documentText);

        return documentWords.stream()
                .anyMatch(NUMBER_WORDS::contains);
    }

    private Set<String> extractKeywords(String text) {

        return Arrays.stream(text.toLowerCase(Locale.ROOT)
                        .split("[^a-z0-9]+"))
                .filter(word -> word.length() > 2)
                .filter(word -> !STOP_WORDS.contains(word))
                .map(this::normalizeWord)
                .collect(Collectors.toCollection(HashSet::new));
    }

    private String normalizeWord(String word) {

        if (word.length() > 5 && word.endsWith("ing")) {
            return word.substring(0, word.length() - 3);
        }

        if (word.length() > 4 && word.endsWith("ed")) {
            return word.substring(0, word.length() - 2);
        }

        if (word.length() > 5 && word.endsWith("al")) {
            return word.substring(0, word.length() - 2);
        }

        if (word.length() > 4 && word.endsWith("ies")) {
            return word.substring(0, word.length() - 3) + "y";
        }

        if (word.length() > 4 && word.endsWith("s")) {
            return word.substring(0, word.length() - 1);
        }

        return word;
    }

    private double calculateKeywordScore(
            Set<String> questionKeywords,
            String documentText) {

        if (questionKeywords.isEmpty()) {
            return 0.0;
        }

        Set<String> documentKeywords = extractKeywords(documentText);

        long matchingKeywords = questionKeywords.stream()
                .filter(documentKeywords::contains)
                .count();

        return (double) matchingKeywords / questionKeywords.size();
    }

    private List<EmbeddedChunk> getEmbeddedChunks() {

        if (embeddedChunks == null) {
            synchronized (this) {
                if (embeddedChunks == null) {

                    List<KnowledgeBaseService.DocumentChunk> chunks =
                            knowledgeBaseService.getChunks();

                    if (chunks.isEmpty()) {
                        embeddedChunks = List.of();
                    } else {

                        List<String> contents = chunks.stream()
                                .map(KnowledgeBaseService.DocumentChunk::content)
                                .toList();

                        List<float[]> vectors =
                                embeddingModel.embed(contents);

                        if (vectors.size() != chunks.size()) {
                            throw new IllegalStateException(
                                    "Embedding count does not match document count"
                            );
                        }

                        embeddedChunks = java.util.stream.IntStream
                                .range(0, chunks.size())
                                .mapToObj(i -> new EmbeddedChunk(
                                        chunks.get(i),
                                        vectors.get(i)
                                ))
                                .toList();
                    }
                }
            }
        }

        return embeddedChunks;
    }

    private double calculateSimilarity(float[] first, float[] second) {

        if (first.length != second.length) {
            return 0.0;
        }

        double dotProduct = 0;
        double firstMagnitude = 0;
        double secondMagnitude = 0;

        for (int i = 0; i < first.length; i++) {
            dotProduct += first[i] * second[i];
            firstMagnitude += first[i] * first[i];
            secondMagnitude += second[i] * second[i];
        }

        if (firstMagnitude == 0 || secondMagnitude == 0) {
            return 0.0;
        }

        return dotProduct /
                (Math.sqrt(firstMagnitude) * Math.sqrt(secondMagnitude));
    }

    private record EmbeddedChunk(
            KnowledgeBaseService.DocumentChunk chunk,
            float[] vector) {
    }

    private record ScoredChunk(
            KnowledgeBaseService.DocumentChunk chunk,
            double semanticScore,
            double keywordScore,
            double combinedScore) {
    }
}
