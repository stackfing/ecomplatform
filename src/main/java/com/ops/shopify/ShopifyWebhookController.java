package com.ops.shopify;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

@RestController
@RequestMapping("/api/webhooks/shopify")
public class ShopifyWebhookController {
    private final ShopifyProperties properties;
    private final ProductService productService;
    private final ObjectMapper objectMapper;
    private final HttpShopifyGateway mapper;

    public ShopifyWebhookController(ShopifyProperties properties, ProductService productService,
                                    ObjectMapper objectMapper, HttpShopifyGateway mapper) {
        this.properties = properties;
        this.productService = productService;
        this.objectMapper = objectMapper;
        this.mapper = mapper;
    }

    @PostMapping("/products")
    public ResponseEntity<Void> productWebhook(@RequestHeader(value = "X-Shopify-Hmac-Sha256", required = false) String signature,
                                               @RequestBody String body) throws Exception {
        if (properties.webhookSecret() == null || properties.webhookSecret().isBlank()) {
            throw new IllegalStateException("Shopify webhook secret is not configured");
        }
        if (!validSignature(body, signature, properties.webhookSecret())) {
            return ResponseEntity.status(401).build();
        }
        JsonNode root = objectMapper.readTree(body);
        productService.upsert(mapper.map(root));
        return ResponseEntity.ok().build();
    }

    static boolean validSignature(String body, String suppliedSignature, String secret) throws Exception {
        if (suppliedSignature == null) return false;
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String expected = Base64.getEncoder().encodeToString(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), suppliedSignature.getBytes(StandardCharsets.UTF_8));
    }
}
