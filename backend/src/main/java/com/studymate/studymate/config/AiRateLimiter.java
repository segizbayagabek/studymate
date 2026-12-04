package com.studymate.studymate.config;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// Each AI request costs money, so one student gets a limited number per hour.
// Kept in memory like SendCodeRateLimiter: it resets on restart, which is fine for one server.
@Component
public class AiRateLimiter {

    static final int MAX_REQUESTS = 20;
    static final Duration WINDOW = Duration.ofHours(1);

    private final Map<Long, Deque<Instant>> requestsByUser = new ConcurrentHashMap<>();

    public void check(Long userId) {
        Instant now = Instant.now();
        Deque<Instant> recent = requestsByUser.computeIfAbsent(userId, key -> new ArrayDeque<>());

        synchronized (recent) {
            while (!recent.isEmpty() && recent.peekFirst().isBefore(now.minus(WINDOW))) {
                recent.pollFirst();
            }
            if (recent.size() >= MAX_REQUESTS) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                        "You've used the AI helper a lot this hour. Try again later.");
            }
            recent.addLast(now);
        }
    }
}
