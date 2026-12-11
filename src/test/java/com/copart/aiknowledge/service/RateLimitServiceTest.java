
package com.copart.aiknowledge.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RateLimitServiceTest {

    @Test
    void shouldAllowFirstTenRequests() {

        RateLimitService rateLimitService =
                new RateLimitService();

        String userId = "test-user";

        for (int i = 1; i <= 10; i++) {
            assertTrue(rateLimitService.allowRequest(userId));
        }
    }

    @Test
    void shouldRejectEleventhRequest() {

        RateLimitService rateLimitService =
                new RateLimitService();

        String userId = "test-user";

        for (int i = 1; i <= 10; i++) {
            rateLimitService.allowRequest(userId);
        }

        assertFalse(rateLimitService.allowRequest(userId));
    }
}
