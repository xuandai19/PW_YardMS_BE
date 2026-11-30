package com.yms.yms.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Validated
@ConfigurationProperties(prefix = "yms.security")
public record SecurityProperties(
        @NotBlank @Size(min = 32) String jwtSecret,
        long expirationSeconds) {
}
