package com.yms.yms.domain.user.service;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class LoginRateLimiter {

    private static final int MAX_ATTEMPTS = 10;
    private static final int MAX_CLIENTS = 10_000;
    private static final Duration WINDOW = Duration.ofMinutes(1);

    private final Clock clock;
    private final Map<String, Window> clients = new LinkedHashMap<>();

    public LoginRateLimiter(Clock clock) {
        this.clock = clock;
    }

    public synchronized Duration tryAcquire(String clientAddress) {
        Instant now = clock.instant();
        Window window = clients.get(clientAddress);
        if (window != null && !now.isBefore(window.startedAt().plus(WINDOW))) {
            clients.remove(clientAddress);
            window = null;
        }

        if (window == null) {
            removeExpired(now);
            if (clients.size() >= MAX_CLIENTS) {
                return WINDOW;
            }
            clients.put(clientAddress, new Window(now, 1));
            return Duration.ZERO;
        }

        if (window.attempts() >= MAX_ATTEMPTS) {
            Duration remaining = Duration.between(now, window.startedAt().plus(WINDOW));
            return remaining.isNegative() || remaining.isZero() ? WINDOW : remaining;
        }
        clients.put(clientAddress, new Window(window.startedAt(), window.attempts() + 1));
        return Duration.ZERO;
    }

    private void removeExpired(Instant now) {
        Iterator<Map.Entry<String, Window>> iterator = clients.entrySet().iterator();
        while (iterator.hasNext()) {
            if (!now.isBefore(iterator.next().getValue().startedAt().plus(WINDOW))) {
                iterator.remove();
            }
        }
    }

    private record Window(Instant startedAt, int attempts) {
    }
}
