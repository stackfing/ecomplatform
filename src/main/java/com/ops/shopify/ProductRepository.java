package com.ops.shopify;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    Optional<Product> findByShopifyId(String shopifyId);
    long countByStatus(String status);

    @Modifying
    @Query(value = "INSERT INTO product (shopify_id, title, description, sku, price, inventory, status, brand, gtin, mpn, image_url, created_at, updated_at) " +
            "VALUES (:shopifyId, :title, :description, :sku, :price, :inventory, :status, :brand, :gtin, :mpn, :imageUrl, :now, :now) " +
            "ON DUPLICATE KEY UPDATE title = VALUES(title), description = VALUES(description), sku = VALUES(sku), price = VALUES(price), " +
            "inventory = VALUES(inventory), status = VALUES(status), brand = VALUES(brand), gtin = VALUES(gtin), mpn = VALUES(mpn), " +
            "image_url = VALUES(image_url), updated_at = VALUES(updated_at)", nativeQuery = true)
    int upsertShopifyProduct(@Param("shopifyId") String shopifyId, @Param("title") String title,
                             @Param("description") String description, @Param("sku") String sku,
                             @Param("price") BigDecimal price, @Param("inventory") int inventory,
                             @Param("status") String status, @Param("brand") String brand,
                             @Param("gtin") String gtin, @Param("mpn") String mpn,
                             @Param("imageUrl") String imageUrl, @Param("now") Instant now);
}
