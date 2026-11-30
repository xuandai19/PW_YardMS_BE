package com.yms.yms.domain.user.service;

import org.junit.jupiter.api.Test;

import java.time.Clock;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoginRateLimiterTest {

    @Test
    void limitsAttemptsPerClientAndAllowsIndependentClients() {
        LoginRateLimiter limiter = new LoginRateLimiter(Clock.systemUTC());

        for (int attempt = 0; attempt < 10; attempt++) {
            assertTrue(limiter.tryAcquire("192.0.2.10").isZero());
        }
        assertFalse(limiter.tryAcquire("192.0.2.10").isZero());
        assertTrue(limiter.tryAcquire("192.0.2.11").isZero());
    }
}
