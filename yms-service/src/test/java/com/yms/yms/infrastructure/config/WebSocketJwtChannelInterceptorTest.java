package com.yms.yms.infrastructure.config;

import com.yms.yms.infrastructure.security.JwtService;
import com.yms.yms.infrastructure.security.YmsUserDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class WebSocketJwtChannelInterceptorTest {

    private final JwtService jwtService = mock(JwtService.class);
    private final YmsUserDetailsService userDetailsService = mock(YmsUserDetailsService.class);
    private final WebSocketJwtChannelInterceptor interceptor =
            new WebSocketJwtChannelInterceptor(jwtService, userDetailsService);
    private final MessageChannel channel = mock(MessageChannel.class);

    @Test
    void connectWithValidBearerTokenAuthenticatesSession() {
        UserDetails user = User.withUsername("driver").password("unused").authorities("ROLE_STAFF").build();
        when(jwtService.extractUsername("valid")).thenReturn("driver");
        when(jwtService.isValid("valid", "driver")).thenReturn(true);
        when(userDetailsService.loadUserByUsername("driver")).thenReturn(user);

        StompHeaderAccessor accessor = connect("Bearer valid");
        interceptor.preSend(message(accessor), channel);

        assertNotNull(accessor.getUser());
    }

    @Test
    void connectWithInvalidBearerTokenIsRejected() {
        UserDetails user = User.withUsername("driver").password("unused").authorities("ROLE_STAFF").build();
        when(jwtService.extractUsername("invalid")).thenReturn("driver");
        when(userDetailsService.loadUserByUsername("driver")).thenReturn(user);
        when(jwtService.isValid("invalid", "driver")).thenReturn(false);

        assertThrows(AccessDeniedException.class,
                () -> interceptor.preSend(message(connect("Bearer invalid")), channel));
    }

    @Test
    void connectWithoutTokenIsRejected() {
        assertThrows(AccessDeniedException.class,
                () -> interceptor.preSend(message(connect(null)), channel));
    }

    private static StompHeaderAccessor connect(String authorization) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        if (authorization != null) {
            accessor.setNativeHeader("Authorization", authorization);
        }
        accessor.setLeaveMutable(true);
        return accessor;
    }

    private static Message<byte[]> message(StompHeaderAccessor accessor) {
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }
}
