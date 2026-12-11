
package com.copart.aiknowledge.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConversationServiceTest {

    private final ConversationService conversationService =
            new ConversationService();

    @Test
    void shouldCreateNewConversation() {
        String conversationId =
                conversationService.createConversation();

        assertNotNull(conversationId);
        assertFalse(conversationId.isEmpty());
        assertTrue(conversationService.getHistory(conversationId).isEmpty());
    }

    @Test
    void shouldStoreAndRetrieveMessages() {
        String conversationId =
                conversationService.createConversation();

        conversationService.addMessage(
                conversationId, "user", "Hello");

        conversationService.addMessage(
                conversationId, "assistant", "Hello! How can I help?");

        List<ConversationService.Message> history =
                conversationService.getHistory(conversationId);

        assertEquals(2, history.size());
        assertEquals("user", history.get(0).role());
        assertEquals("Hello", history.get(0).content());
        assertEquals("assistant", history.get(1).role());
    }

    @Test
    void shouldKeepOnlyLatestTenMessages() {
        String conversationId =
                conversationService.createConversation();

        for (int i = 1; i <= 12; i++) {
            conversationService.addMessage(
                    conversationId, "user", "Message " + i);
        }

        List<ConversationService.Message> history =
                conversationService.getHistory(conversationId);

        assertEquals(10, history.size());
        assertEquals("Message 3", history.get(0).content());
        assertEquals("Message 12",
                history.get(history.size() - 1).content());
    }

    @Test
    void shouldClearConversation() {
        String conversationId =
                conversationService.createConversation();

        conversationService.addMessage(
                conversationId, "user", "Test message");

        conversationService.clearConversation(conversationId);

        assertTrue(conversationService.getHistory(conversationId).isEmpty());
    }

    @Test
    void shouldReturnEmptyHistoryForUnknownConversation() {
        List<ConversationService.Message> history =
                conversationService.getHistory("unknown-id");

        assertTrue(history.isEmpty());
    }
}
