package com.ops.shopify;

import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

class ShopifyWebhookControllerTest {
    @Test
    void acceptsValidHmacAndRejectsTampering() throws Exception {
        String body = "{\"id\":123}";
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec("secret".getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String signature = Base64.getEncoder().encodeToString(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
        assertThat(ShopifyWebhookController.validSignature(body, signature, "secret")).isTrue();
        assertThat(ShopifyWebhookController.validSignature(body + " ", signature, "secret")).isFalse();
        assertThat(ShopifyWebhookController.validSignature(body, null, "secret")).isFalse();
    }
}
