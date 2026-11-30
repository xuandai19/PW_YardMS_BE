package com.yms.yms.domain.user.controller;

import com.yms.yms.domain.user.service.AuthService;
import com.yms.yms.domain.user.service.LoginRateLimiter;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.http.HttpStatus;

import java.time.Clock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class AuthControllerTest {

    @Test
    void rateLimitedLoginReturns429AndRetryGuidanceWithoutAuthenticating() {
        AuthService authService = mock(AuthService.class);
        LoginRateLimiter rateLimiter = new LoginRateLimiter(Clock.systemUTC());
        AuthController controller = new AuthController(authService, rateLimiter);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("192.0.2.20");
        for (int attempt = 0; attempt < 10; attempt++) {
            rateLimiter.tryAcquire(request.getRemoteAddr());
        }

        var response = controller.login(new AuthController.LoginRequest("user", "password"), request);

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, response.getStatusCode());
        assertNotNull(response.getHeaders().getFirst("Retry-After"));
        assertFalse(response.getBody().success());
        assertEquals("Too many login attempts. Please try again later.", response.getBody().message());
        verifyNoInteractions(authService);
    }
}
