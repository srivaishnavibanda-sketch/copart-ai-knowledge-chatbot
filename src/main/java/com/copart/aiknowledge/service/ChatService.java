
package com.copart.aiknowledge.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ChatService {

    private final RetrievalService retrievalService;
    private final OpenAIService openAIService;
    private final UsageService usageService;
    private final ConversationService conversationService;

    @Value("${chat.max-input-tokens:4000}")
    private int maxInputTokens;

    @Value("${chat.max-output-tokens:500}")
    private int maxOutputTokens;

    @Value("${chat.max-history-tokens:1200}")
    private int maxHistoryTokens;

    private static final Set<String> STOP_WORDS = Set.of(
            "the", "is", "are", "was", "were", "what", "how",
            "when", "where", "why", "who", "can", "could",
            "should", "would", "does", "do", "did", "a",
            "an", "and", "or", "to", "for", "of", "in",
            "on", "at", "by", "with", "from", "be", "it",
            "this", "that", "employees", "employee"
    );

    public ChatService(
            RetrievalService retrievalService,
            OpenAIService openAIService,
            UsageService usageService,
            ConversationService conversationService) {

        this.retrievalService = retrievalService;
        this.openAIService = openAIService;
        this.usageService = usageService;
        this.conversationService = conversationService;
    }

    public ChatResult getResponse(String question, String conversationId) {

        List<ConversationService.Message> history =
                conversationService.getHistory(conversationId);

        List<ConversationService.Message> previousMessages =
                history.size() > 0
                        ? history.subList(0, history.size() - 1)
                        : List.of();

        String conversationHistory = buildLimitedHistory(previousMessages);

        List<KnowledgeBaseService.DocumentChunk> results =
                retrievalService.retrieve(question);

        if (results.isEmpty()) {
            return new ChatResult(
                    "I could not find that information in the available knowledge base.",
                    List.of(),
                    0, 0, 0, 0.0
            );
        }

        String context = results.stream()
                .map(chunk -> "Source: " + chunk.source()
                        + "\nContent: " + chunk.content())
                .collect(Collectors.joining("\n\n"));

        String promptTemplate = """
                You are a Copart employee knowledge assistant.

                Answer using ONLY the knowledge-base information below.
                Do not invent information.
                Use conversation history to understand follow-up questions.
                Conversation history is context, not a source of factual information.
                If the knowledge base does not answer the question, reply:
                I could not find that information in the available knowledge base.

                Give a direct, concise answer to the user's question.
                Do not repeat unrelated policy information.
                Mention only the source filenames actually used.
                Keep the answer under 150 words.

                CONVERSATION HISTORY:
                %s

                KNOWLEDGE BASE:
                %s

                USER QUESTION:
                %s
                """;

        String prompt = promptTemplate.formatted(
                conversationHistory, context, question);

        int maximumInputCharacters = maxInputTokens * 4;

        if (prompt.length() > maximumInputCharacters) {

            int fixedCharacters = prompt.length() - context.length();

            int allowedContextCharacters =
                    maximumInputCharacters - fixedCharacters;

            if (allowedContextCharacters <= 0) {
                return new ChatResult(
                        "The question and conversation history are too long to process within the input token limit.",
                        List.of(),
                        0, 0, 0, 0.0
                );
            }

            context = context.substring(
                    0, Math.min(context.length(), allowedContextCharacters));

            prompt = promptTemplate.formatted(
                    conversationHistory, context, question);
        }

        long inputTokens = (prompt.length() + 3) / 4;

        if (!usageService.canProcess(inputTokens, maxOutputTokens)) {
            return new ChatResult(
                    "Daily token or cost budget reached. Please try again tomorrow.",
                    List.of(),
                    0, 0, 0, 0.0
            );
        }

        String answer;
        List<String> sources;

        try {

            answer = openAIService.generateAnswer(prompt);

            sources = results.stream()
                    .map(KnowledgeBaseService.DocumentChunk::source)
                    .distinct()
                    .toList();

        } catch (org.springframework.web.client.HttpClientErrorException e) {

            // Local fallback: find the most relevant sentence
            // across all retrieved knowledge-base chunks.

            KnowledgeBaseService.DocumentChunk bestChunk = null;
            String bestSentence = null;
            int highestScore = 0;

            for (KnowledgeBaseService.DocumentChunk chunk : results) {

                String[] sentences = chunk.content()
                        .split("(?<=[.!?])\\s+");

                for (String sentence : sentences) {

                    int score = calculateSentenceScore(question, sentence);

                    if (score > highestScore) {
                        highestScore = score;
                        bestSentence = sentence.trim();
                        bestChunk = chunk;
                    }
                }
            }

            if (bestSentence == null || bestChunk == null) {
                return new ChatResult(
                        "I could not find that information in the available knowledge base.",
                        List.of(),
                        0, 0, 0, 0.0
                );
            }

            answer = bestSentence
                    + " (Source: " + bestChunk.source() + ")";

            sources = List.of(bestChunk.source());
        }

        long outputTokens = Math.min(
                (answer.length() + 3) / 4,
                maxOutputTokens
        );

        long totalTokens = inputTokens + outputTokens;

        double estimatedCost =
                usageService.calculateCost(inputTokens, outputTokens);

        usageService.recordUsage(inputTokens, outputTokens);

        return new ChatResult(
                answer,
                sources,
                inputTokens,
                outputTokens,
                totalTokens,
                estimatedCost
        );
    }

    private int calculateSentenceScore(String question, String sentence) {

        String questionLower = question.toLowerCase();
        String sentenceLower = sentence.toLowerCase();

        Set<String> questionWords = tokenize(questionLower);
        Set<String> sentenceWords = tokenize(sentenceLower);

        int score = 0;

        // Give points for matching meaningful question words.
        for (String word : questionWords) {
            if (sentenceWords.contains(word)) {
                score += 3;
            }
        }

        // Give additional importance to a matching policy heading.
        if (sentence.contains(":")) {

            String heading = sentence.substring(
                    0, sentence.indexOf(":")).toLowerCase();

            Set<String> headingWords = tokenize(heading);

            for (String word : questionWords) {
                if (headingWords.contains(word)) {
                    score += 5;
                }
            }
        }

        // Understand common ways users ask about entitlements.
        if (questionLower.contains("entitlement")
                || questionLower.contains("entitled")
                || questionLower.contains("allowance")) {

            if (sentenceLower.contains("receive")
                    || sentenceLower.contains("entitled")
                    || sentenceLower.contains("provided")) {
                score += 5;
            }

            if (sentenceLower.contains("working days")) {
                score += 3;
            }

            if (sentenceLower.contains("per calendar year")) {
                score += 3;
            }

            if (sentenceLower.contains("carry forward")
                    || sentenceLower.contains("unused")) {
                score -= 4;
            }
        }

        // Prefer acknowledgement-related sentences for response-time questions.
        if (questionLower.contains("how quickly")
                || questionLower.contains("how long")
                || questionLower.contains("acknowledge")) {

            if (sentenceLower.contains("acknowledge")) {
                score += 5;
            }
        }

        return score;
    }

    private Set<String> tokenize(String text) {

        return java.util.Arrays.stream(text.split("\\W+"))
                .filter(word -> word.length() > 2)
                .filter(word -> !STOP_WORDS.contains(word))
                .collect(Collectors.toSet());
    }

    private String buildLimitedHistory(
            List<ConversationService.Message> messages) {

        int remainingCharacters = Math.max(0, maxHistoryTokens * 4);

        List<String> selectedMessages = new ArrayList<>();

        for (int i = messages.size() - 1; i >= 0; i--) {

            if (remainingCharacters <= 0) {
                break;
            }

            ConversationService.Message message = messages.get(i);

            String prefix = message.role() + ": ";
            String formattedMessage = prefix + message.content();

            if (formattedMessage.length() <= remainingCharacters) {

                selectedMessages.add(formattedMessage);
                remainingCharacters -= formattedMessage.length();

            } else {

                if (remainingCharacters > prefix.length()) {

                    int allowedContentCharacters =
                            remainingCharacters - prefix.length();

                    String content = message.content();

                    String truncatedMessage = prefix
                            + content.substring(
                            Math.max(
                                    0,
                                    content.length() - allowedContentCharacters
                            )
                    );

                    selectedMessages.add(truncatedMessage);

                } else {

                    selectedMessages.add(
                            formattedMessage.substring(
                                    formattedMessage.length() - remainingCharacters
                            )
                    );
                }

                break;
            }
        }

        Collections.reverse(selectedMessages);

        return String.join("\n", selectedMessages);
    }

    public record ChatResult(
            String answer,
            List<String> sources,
            long inputTokens,
            long outputTokens,
            long totalTokens,
            double estimatedCostUSD
    ) {}
}
