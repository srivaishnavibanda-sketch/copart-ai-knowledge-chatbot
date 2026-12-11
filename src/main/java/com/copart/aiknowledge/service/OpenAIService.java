
package com.copart.aiknowledge.service;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Service
public class OpenAIService {

    @Value("${openai.api-key}")
    private String apiKey;

    @Value("${openai.base-url}")
    private String baseUrl;

    @Value("${openai.chat-model}")
    private String chatModel;

    @Value("${chat.max-output-tokens:500}")
    private int maxOutputTokens;

    private final RestClient restClient = RestClient.create();

    public String generateAnswer(String prompt) {

        JsonNode response = restClient.post()
                .uri(baseUrl + "/responses")
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .body(Map.of(
                        "model", chatModel,
                        "input", prompt,
                        "max_output_tokens", maxOutputTokens
                ))
                .retrieve()
                .body(JsonNode.class);

        if (response == null) {
            throw new RuntimeException("Empty response from OpenAI");
        }

        JsonNode output = response.path("output");

        for (JsonNode item : output) {
            if ("message".equals(item.path("type").asText())) {
                for (JsonNode content : item.path("content")) {
                    if ("output_text".equals(
                            content.path("type").asText())) {
                        return content.path("text").asText();
                    }
                }
            }
        }

        throw new RuntimeException(
                "Could not extract answer from OpenAI response");
    }
}
