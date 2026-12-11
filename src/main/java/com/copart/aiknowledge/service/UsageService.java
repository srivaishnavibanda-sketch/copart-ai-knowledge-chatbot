
package com.copart.aiknowledge.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class UsageService {

    @Value("${chat.input-cost-per-1k}")
    private double inputCostPer1k;

    @Value("${chat.output-cost-per-1k}")
    private double outputCostPer1k;

    @Value("${chat.daily-token-budget}")
    private long dailyTokenBudget;

    @Value("${chat.daily-cost-budget}")
    private double dailyCostBudget;

    private long requestCount = 0;
    private long inputTokens = 0;
    private long outputTokens = 0;
    private double estimatedCost = 0.0;

    private LocalDate usageDate = LocalDate.now();

    private void resetIfNewDay() {
        if (!usageDate.equals(LocalDate.now())) {
            requestCount = 0;
            inputTokens = 0;
            outputTokens = 0;
            estimatedCost = 0.0;
            usageDate = LocalDate.now();
        }
    }

    // Calculate estimated cost for an individual request.
    public synchronized double calculateCost(
            long input, long output) {

        double inputCost = (input / 1000.0) * inputCostPer1k;
        double outputCost = (output / 1000.0) * outputCostPer1k;

        return inputCost + outputCost;
    }

    // Check whether the next request fits within both daily budgets.

    public synchronized boolean canProcess(
            long estimatedInputTokens,
            long estimatedOutputTokens) {

        resetIfNewDay();

        long estimatedTotalTokens =
                estimatedInputTokens + estimatedOutputTokens;

        if (getTotalTokens() + estimatedTotalTokens > dailyTokenBudget) {
            return false;
        }

        double projectedCost = estimatedCost
                + calculateCost(
                estimatedInputTokens,
                estimatedOutputTokens
        );

        return projectedCost < dailyCostBudget;
    }


    public synchronized void recordUsage(long input, long output) {

        resetIfNewDay();

        requestCount++;
        inputTokens += input;
        outputTokens += output;

        estimatedCost += calculateCost(input, output);
    }

    public synchronized long getTotalTokens() {
        resetIfNewDay();
        return inputTokens + outputTokens;
    }

    public synchronized long getRequestCount() {
        resetIfNewDay();
        return requestCount;
    }

    public synchronized long getInputTokens() {
        resetIfNewDay();
        return inputTokens;
    }

    public synchronized long getOutputTokens() {
        resetIfNewDay();
        return outputTokens;
    }

    public synchronized double getEstimatedCost() {
        resetIfNewDay();
        return estimatedCost;
    }

    public synchronized boolean isCostBudgetExceeded() {
        resetIfNewDay();
        return estimatedCost >= dailyCostBudget;
    }

    public synchronized long getDailyTokenBudget() {
        return dailyTokenBudget;
    }

    public synchronized double getDailyCostBudget() {
        return dailyCostBudget;
    }
}
