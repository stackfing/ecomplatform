package com.ops.shopify;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.shopify")
public record ShopifyProperties(boolean enabled, String shopDomain, String accessToken, String apiVersion, String webhookSecret) {
}
