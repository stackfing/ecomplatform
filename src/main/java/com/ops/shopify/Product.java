package com.ops.shopify;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "product", uniqueConstraints = @UniqueConstraint(name = "uk_product_shopify_id", columnNames = "shopify_id"))
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "shopify_id", nullable = false, length = 40)
    private String shopifyId;
    @Column(nullable = false, length = 500)
    private String title;
    @Column(columnDefinition = "longtext")
    private String description;
    @Column(length = 120)
    private String sku;
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal price = BigDecimal.ZERO;
    @Column(name = "gross_margin", precision = 14, scale = 2)
    private BigDecimal grossMargin;
    @Column(length = 8)
    private String currency = "USD";
    @Column(nullable = false)
    private int inventory;
    @Column(nullable = false, length = 40)
    private String status;
    @Column(length = 255)
    private String brand;
    @Column(length = 100)
    private String gtin;
    @Column(length = 100)
    private String mpn;
    @Column(name = "image_url", length = 1000)
    private String imageUrl;
    @Column(name = "seo_title", length = 500)
    private String seoTitle;
    @Column(name = "seo_description", columnDefinition = "text")
    private String seoDescription;
    @Column(name = "feed_title", length = 500)
    private String feedTitle;
    @Column(name = "feed_description", columnDefinition = "text")
    private String feedDescription;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() { createdAt = updatedAt = Instant.now(); }
    @PreUpdate
    void onUpdate() { updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public String getShopifyId() { return shopifyId; }
    public void setShopifyId(String shopifyId) { this.shopifyId = shopifyId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public BigDecimal getGrossMargin() { return grossMargin; }
    public void setGrossMargin(BigDecimal grossMargin) { this.grossMargin = grossMargin; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public int getInventory() { return inventory; }
    public void setInventory(int inventory) { this.inventory = inventory; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }
    public String getGtin() { return gtin; }
    public void setGtin(String gtin) { this.gtin = gtin; }
    public String getMpn() { return mpn; }
    public void setMpn(String mpn) { this.mpn = mpn; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public String getSeoTitle() { return seoTitle; }
    public void setSeoTitle(String seoTitle) { this.seoTitle = seoTitle; }
    public String getSeoDescription() { return seoDescription; }
    public void setSeoDescription(String seoDescription) { this.seoDescription = seoDescription; }
    public String getFeedTitle() { return feedTitle; }
    public void setFeedTitle(String feedTitle) { this.feedTitle = feedTitle; }
    public String getFeedDescription() { return feedDescription; }
    public void setFeedDescription(String feedDescription) { this.feedDescription = feedDescription; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
