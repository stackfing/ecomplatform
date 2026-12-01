package com.ops.shopify;

import java.util.List;

public interface ShopifyGateway {
    List<ShopifyProductData> fetchProducts();
    void updateProductContent(String shopifyId, String title, String bodyHtml, String seoTitle, String seoDescription);
}
