
package com.copart.aiknowledge.service;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ConversationService {

    public record Message(String role, String content) {}

    private final Map<String, List<Message>> conversations =
            new ConcurrentHashMap<>();

    public String createConversation() {
        String conversationId = UUID.randomUUID().toString();
        conversations.put(conversationId,
                new ArrayList<>());
        return conversationId;
    }

    public synchronized void addMessage(
            String conversationId,
            String role,
            String content) {

        List<Message> history = conversations.computeIfAbsent(
                conversationId,
                key -> new ArrayList<>());

        history.add(new Message(role, content));

        // Keep only the latest 10 messages (5 exchanges).
        while (history.size() > 10) {
            history.remove(0);
        }
    }

    public List<Message> getHistory(String conversationId) {
        return new ArrayList<>(
                conversations.getOrDefault(
                        conversationId,
                        List.of()));
    }

    public void clearConversation(String conversationId) {
        conversations.remove(conversationId);
    }
}
