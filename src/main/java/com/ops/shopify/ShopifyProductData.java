package com.ops.shopify;

import java.math.BigDecimal;

public record ShopifyProductData(String shopifyId, String title, String description, String sku,
                                 BigDecimal price, int inventory, String status, String brand,
                                 String gtin, String mpn, String imageUrl) {
}
