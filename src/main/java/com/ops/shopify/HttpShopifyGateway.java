package com.ops.shopify;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ops.core.integration.ExternalApiExecutor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class HttpShopifyGateway implements ShopifyGateway {
    private final ShopifyProperties properties;
    private final ExternalApiExecutor executor;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public HttpShopifyGateway(ShopifyProperties properties, ExternalApiExecutor executor,
                              ObjectMapper objectMapper, RestClient.Builder builder) {
        this.properties = properties;
        this.executor = executor;
        this.objectMapper = objectMapper;
        this.restClient = builder.build();
    }

    @Override
    public List<ShopifyProductData> fetchProducts() {
        requireEnabled();
        List<ShopifyProductData> result = new ArrayList<>();
        long sinceId = 0;
        while (true) {
            long requestedSinceId = sinceId;
            JsonNode root = executor.execute("shopify", "products.list", () -> restClient.get()
                    .uri(baseUrl() + "/admin/api/" + properties.apiVersion() + "/products.json?limit=250&since_id=" + requestedSinceId)
                    .header("X-Shopify-Access-Token", properties.accessToken())
                    .retrieve().body(JsonNode.class));
            List<ShopifyProductData> page = new ArrayList<>();
            if (root != null && root.path("products").isArray()) {
                for (JsonNode product : root.path("products")) page.add(map(product));
            }
            result.addAll(page);
            if (page.size() < 250) return result;
            sinceId = Long.parseLong(page.get(page.size() - 1).shopifyId());
        }
    }

    @Override
    public void updateProductContent(String shopifyId, String title, String bodyHtml, String seoTitle, String seoDescription) {
        requireEnabled();
        Map<String, Object> product = Map.of("id", Long.parseLong(shopifyId), "title", title,
                "body_html", bodyHtml == null ? "" : bodyHtml,
                "metafields_global_title_tag", seoTitle == null ? title : seoTitle,
                "metafields_global_description_tag", seoDescription == null ? "" : seoDescription);
        executor.execute("shopify", "products.update." + shopifyId, () -> restClient.put()
                .uri(baseUrl() + "/admin/api/" + properties.apiVersion() + "/products/" + shopifyId + ".json")
                .header("X-Shopify-Access-Token", properties.accessToken())
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("product", product))
                .retrieve().toBodilessEntity());
    }

    ShopifyProductData map(JsonNode product) {
        JsonNode variant = product.path("variants").isArray() && !product.path("variants").isEmpty()
                ? product.path("variants").get(0) : objectMapper.createObjectNode();
        BigDecimal price = variant.path("price").isNumber() || variant.hasNonNull("price")
                ? new BigDecimal(variant.path("price").asText("0")) : BigDecimal.ZERO;
        return new ShopifyProductData(product.path("id").asText(), product.path("title").asText("Untitled"),
                product.path("body_html").asText(null), variant.path("sku").asText(null), price,
                variant.path("inventory_quantity").asInt(0), product.path("status").asText("unknown"),
                product.path("vendor").asText(null), variant.path("barcode").asText(null),
                variant.path("mpn").asText(null), product.path("image").path("src").asText(null));
    }

    private String baseUrl() { return "https://" + properties.shopDomain(); }
    private void requireEnabled() {
        if (!properties.enabled() || properties.shopDomain().isBlank() || properties.accessToken().isBlank()) {
            throw new IllegalStateException("Shopify integration is disabled or not configured");
        }
    }
}
