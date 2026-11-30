package com.yms.yms.infrastructure.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProductionSecretValidatorTest {

    @Test
    void acceptsStrongSecretsAndExplicitOrigins() {
        MockEnvironment environment = configuredEnvironment();

        assertDoesNotThrow(() ->
                new ProductionSecretValidator(environment, new CorsProperties(List.of("https://app.example.test"))));
    }

    @Test
    void rejectsMissingOrShortSecretsAndWildcardOrigins() {
        MockEnvironment environment = new MockEnvironment()
                .withProperty("JWT_SECRET", "short")
                .withProperty("QR_HMAC_SECRET", "short")
                .withProperty("MINIO_SECRET_KEY", "short");

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> new ProductionSecretValidator(environment, new CorsProperties(List.of("*"))));

        assertTrue(error.getMessage().contains("JWT_SECRET"));
        assertTrue(error.getMessage().contains("QR_HMAC_SECRET"));
        assertTrue(error.getMessage().contains("MINIO_SECRET_KEY"));
        assertTrue(error.getMessage().contains("CORS_ALLOWED_ORIGINS"));
    }

    private static MockEnvironment configuredEnvironment() {
        return new MockEnvironment()
                .withProperty("JWT_SECRET", "a".repeat(32))
                .withProperty("QR_HMAC_SECRET", "b".repeat(32))
                .withProperty("MINIO_SECRET_KEY", "c".repeat(32));
    }
}
