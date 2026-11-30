package com.yms.yms.infrastructure.security;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Component
public class TokenRepository {

    private final JdbcTemplate jdbc;

    public TokenRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public void save(String refreshToken, UUID userId, long ttlSeconds) {
        jdbc.update("""
                INSERT INTO refresh_tokens (token_hash, user_id, expires_at, created_at)
                VALUES (?, ?, ?, ?)
                """, hash(refreshToken), userId, Timestamp.from(Instant.now().plusSeconds(ttlSeconds)),
                Timestamp.from(Instant.now()));
    }

    @Transactional
    public UUID consume(String refreshToken) {
        List<UUID> consumed = jdbc.query("""
                DELETE FROM refresh_tokens
                WHERE token_hash = ? AND expires_at > CURRENT_TIMESTAMP
                RETURNING user_id
                """, (resultSet, rowNum) -> resultSet.getObject("user_id", UUID.class), hash(refreshToken));
        return consumed.isEmpty() ? null : consumed.get(0);
    }

    public void revoke(String refreshToken) {
        jdbc.update("DELETE FROM refresh_tokens WHERE token_hash = ?", hash(refreshToken));
    }

    public void revokeAllForUser(UUID userId) {
        jdbc.update("DELETE FROM refresh_tokens WHERE user_id = ?", userId);
    }

    @Scheduled(fixedDelayString = "${yms.security.refresh-token-cleanup-ms:3600000}")
    public void deleteExpired() {
        jdbc.update("DELETE FROM refresh_tokens WHERE expires_at <= CURRENT_TIMESTAMP");
    }

    private static String hash(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Refresh token must not be blank");
        }
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
