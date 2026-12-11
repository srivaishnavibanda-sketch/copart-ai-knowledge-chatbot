
package com.copart.aiknowledge.controller;

import com.copart.aiknowledge.service.ChatService;
import com.copart.aiknowledge.service.RateLimitService;
import com.copart.aiknowledge.service.ConversationService;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class ChatController {

    private final ChatService chatService;
    private final RateLimitService rateLimitService;
    private final ConversationService conversationService;

    public ChatController(
            ChatService chatService,
            RateLimitService rateLimitService,
            ConversationService conversationService) {

        this.chatService = chatService;
        this.rateLimitService = rateLimitService;
        this.conversationService = conversationService;
    }

    @PostMapping("/chat")
    public ResponseEntity<?> chat(
            @RequestBody Map<String, String> request,
            HttpServletRequest httpRequest) {

        String question = request.get("question");

        if (question == null || question.isBlank()) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", "Question cannot be empty"));
        }

        String userId = httpRequest.getRemoteAddr();

        if (!rateLimitService.allowRequest(userId)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of(
                            "error",
                            "Rate limit exceeded. Maximum 10 requests per minute."
                    ));
        }

        String conversationId = request.get("conversationId");

        if (conversationId == null || conversationId.isBlank()) {
            conversationId = conversationService.createConversation();
        }

        conversationService.addMessage(
                conversationId, "user", question);

        ChatService.ChatResult result =
                chatService.getResponse(question, conversationId);

        conversationService.addMessage(
                conversationId, "assistant", result.answer());

        return ResponseEntity.ok(Map.of(
                "conversationId", conversationId,
                "question", question,
                "answer", result.answer(),
                "sources", result.sources(),
                "usage", Map.of(
                        "inputTokens", result.inputTokens(),
                        "outputTokens", result.outputTokens(),
                        "totalTokens", result.totalTokens(),
                        "estimatedCostUSD", result.estimatedCostUSD()
                ),
                "history", conversationService.getHistory(conversationId)
        ));
    }

    @GetMapping("/conversations/{id}")
    public ResponseEntity<?> getConversation(@PathVariable String id) {
        return ResponseEntity.ok(
                conversationService.getHistory(id));
    }

    @DeleteMapping("/conversations/{id}")
    public ResponseEntity<Map<String, String>> clearConversation(
            @PathVariable String id) {

        conversationService.clearConversation(id);

        return ResponseEntity.ok(Map.of(
                "message", "Conversation cleared successfully"));
    }
}
