package com.ops.core.integration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.integrations")
public record IntegrationProperties(int maxAttempts, long minIntervalMs) {
    public IntegrationProperties {
        if (maxAttempts <= 0) maxAttempts = 3;
        if (minIntervalMs < 0) minIntervalMs = 500;
    }
}
