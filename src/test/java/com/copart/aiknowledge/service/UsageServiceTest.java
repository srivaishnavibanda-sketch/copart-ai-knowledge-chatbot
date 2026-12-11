
package com.copart.aiknowledge.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class UsageServiceTest {

    private UsageService usageService;

    @BeforeEach
    void setUp() {
        usageService = new UsageService();

        ReflectionTestUtils.setField(
                usageService, "inputCostPer1k", 0.0004);

        ReflectionTestUtils.setField(
                usageService, "outputCostPer1k", 0.0016);

        ReflectionTestUtils.setField(
                usageService, "dailyTokenBudget", 10000L);

        ReflectionTestUtils.setField(
                usageService, "dailyCostBudget", 0.10);
    }

    @Test
    void shouldTrackTokenUsage() {
        usageService.recordUsage(200, 100);

        assertEquals(200, usageService.getInputTokens());
        assertEquals(100, usageService.getOutputTokens());
        assertEquals(300, usageService.getTotalTokens());
        assertEquals(1, usageService.getRequestCount());
    }

    @Test
    void shouldCalculateEstimatedCost() {
        double cost = usageService.calculateCost(1000, 1000);

        assertEquals(0.002, cost, 0.000001);
    }

    @Test
    void shouldAllowRequestsWithinTokenBudget() {
        assertTrue(usageService.canProcess(400, 100));
    }

    @Test
    void shouldRejectRequestsWhenTokenBudgetExceeded() {
        usageService.recordUsage(9000, 0);

        assertFalse(usageService.canProcess(2000, 0));
    }

    @Test
    void shouldRejectRequestsWhenCostBudgetExceeded() {
        ReflectionTestUtils.setField(
                usageService, "dailyTokenBudget", 1000000L);

        usageService.recordUsage(250000, 0);

        assertTrue(usageService.isCostBudgetExceeded());
        assertFalse(usageService.canProcess(100, 0));
    }
}
