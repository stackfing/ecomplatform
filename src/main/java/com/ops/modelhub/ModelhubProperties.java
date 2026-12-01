package com.ops.modelhub;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.modelhub")
public record ModelhubProperties(double minimumScore, long leaseMinutes, int maxAutomaticRounds) {
}
