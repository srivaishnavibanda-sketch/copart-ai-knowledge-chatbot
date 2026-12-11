
package com.copart.aiknowledge.controller;

import com.copart.aiknowledge.service.UsageService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class UsageController {

    private final UsageService usageService;

    public UsageController(UsageService usageService) {
        this.usageService = usageService;
    }

    @GetMapping("/usage")
    public Map<String, Object> getUsage() {

        return Map.of(
                "requestCount", usageService.getRequestCount(),
                "inputTokens", usageService.getInputTokens(),
                "outputTokens", usageService.getOutputTokens(),
                "totalTokens", usageService.getTotalTokens(),
                "estimatedCostUSD",
                usageService.getEstimatedCost()
        );
    }
}
