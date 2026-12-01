package com.ops.feed;

import com.ops.shopify.Product;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class FeedDiagnosticsTest {
    @Test
    void reportsRequiredFieldsAndIdentifiers() {
        Product product = new Product();
        product.setTitle("");
        product.setPrice(BigDecimal.ZERO);
        product.setCurrency("USD");
        assertThat(FeedDiagnostics.inspect(product)).extracting(FeedProblem::type)
                .contains("MISSING_TITLE", "INVALID_PRICE", "MISSING_IMAGE", "MISSING_IDENTIFIERS");
    }

    @Test
    void acceptsCompleteProduct() {
        Product product = new Product();
        product.setTitle("Merino Wool Scarf");
        product.setDescription("A warm scarf");
        product.setPrice(new BigDecimal("39.90"));
        product.setCurrency("USD");
        product.setImageUrl("https://example.com/scarf.jpg");
        product.setBrand("Example");
        product.setGtin("1234567890123");
        product.setInventory(4);
        assertThat(FeedDiagnostics.inspect(product)).isEmpty();
    }

    @Test
    void optimizedTitleAddsBrandAndCapsLength() {
        Product product = new Product();
        product.setTitle("A".repeat(160));
        product.setBrand("Example");
        String title = FeedDiagnostics.optimizedTitle(product);
        assertThat(title).startsWith("Example ");
        assertThat(title).hasSizeLessThanOrEqualTo(150);
    }
}
