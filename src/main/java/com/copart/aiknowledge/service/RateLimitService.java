
package com.copart.aiknowledge.service;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RateLimitService {

    private static final int MAX_REQUESTS = 10;
    private static final long TIME_WINDOW_SECONDS = 60;

    private final ConcurrentHashMap<String, Deque<Long>> requests =
            new ConcurrentHashMap<>();

    public synchronized boolean allowRequest(String userId) {

        long currentTime = Instant.now().getEpochSecond();

        Deque<Long> userRequests = requests.computeIfAbsent(
                userId, key -> new ArrayDeque<>());

        while (!userRequests.isEmpty()
                && currentTime - userRequests.peekFirst()
                >= TIME_WINDOW_SECONDS) {
            userRequests.pollFirst();
        }

        if (userRequests.size() >= MAX_REQUESTS) {
            return false;
        }

        userRequests.addLast(currentTime);
        return true;
    }
}
