package com.yms.yms.infrastructure.config;

import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Component
@Profile("prod")
public class ProductionSecretValidator {

    public ProductionSecretValidator(Environment environment, CorsProperties corsProperties) {
        List<String> invalid = new ArrayList<>();
        requireStrong(environment, invalid, "JWT_SECRET");
        requireStrong(environment, invalid, "QR_HMAC_SECRET");
        requireStrong(environment, invalid, "MINIO_SECRET_KEY");
        if (corsProperties.allowedOrigins().isEmpty()
                || corsProperties.allowedOrigins().stream().anyMatch(origin -> origin.isBlank() || "*".equals(origin))) {
            invalid.add("CORS_ALLOWED_ORIGINS (must contain explicit origins)");
        }
        if (!invalid.isEmpty()) {
            throw new IllegalStateException("Production configuration is invalid: " + String.join(", ", invalid));
        }
    }

    private static void requireStrong(Environment environment, List<String> invalid, String name) {
        String secret = environment.getProperty(name);
        if (secret == null || secret.isBlank() || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            invalid.add(name + " (minimum 32 bytes)");
        }
    }
}
