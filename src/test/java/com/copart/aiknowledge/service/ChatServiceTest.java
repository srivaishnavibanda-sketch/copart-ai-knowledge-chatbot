
package com.copart.aiknowledge.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class ChatServiceTest {

    private ChatService chatService;

    @BeforeEach
    void setUp() {
        chatService = new ChatService(
                mock(RetrievalService.class),
                mock(OpenAIService.class),
                mock(UsageService.class),
                mock(ConversationService.class)
        );
    }

    @Test
    void shouldReturnEmptyHistoryWhenNoMessages() {

        String result = ReflectionTestUtils.invokeMethod(
                chatService,
                "buildLimitedHistory",
                List.of()
        );

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void shouldKeepNewestMessagesWithinHistoryLimit() {

        ReflectionTestUtils.setField(
                chatService,
                "maxHistoryTokens",
                10
        );

        List<ConversationService.Message> messages = List.of(
                new ConversationService.Message("user", "old message"),
                new ConversationService.Message("assistant", "old reply"),
                new ConversationService.Message("user", "newest question")
        );

        String result = ReflectionTestUtils.invokeMethod(
                chatService,
                "buildLimitedHistory",
                messages
        );

        assertNotNull(result);
        assertTrue(result.contains("newest question"));
        assertFalse(result.contains("old message"));
    }

    @Test
    void shouldNotExceedConfiguredHistoryLimit() {

        int maxHistoryTokens = 5;

        ReflectionTestUtils.setField(
                chatService,
                "maxHistoryTokens",
                maxHistoryTokens
        );

        List<ConversationService.Message> messages = List.of(
                new ConversationService.Message(
                        "user",
                        "This is a very long conversation message for testing"
                )
        );

        String result = ReflectionTestUtils.invokeMethod(
                chatService,
                "buildLimitedHistory",
                messages
        );

        assertNotNull(result);
        assertTrue(result.length() <= maxHistoryTokens * 4);
    }
}
