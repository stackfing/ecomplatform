package com.ops.feed;

import com.ops.shopify.Product;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class FeedDiagnostics {
    private FeedDiagnostics() {}

    public static List<FeedProblem> inspect(Product product) {
        List<FeedProblem> issues = new ArrayList<>();
        String title = blank(product.getFeedTitle()) ? product.getTitle() : product.getFeedTitle();
        String description = blank(product.getFeedDescription()) ? product.getDescription() : product.getFeedDescription();
        if (blank(title)) issues.add(new FeedProblem("MISSING_TITLE", "HIGH", "Product title is required"));
        else if (title.length() > 150) issues.add(new FeedProblem("TITLE_TOO_LONG", "MEDIUM", "Feed title exceeds 150 characters"));
        if (blank(description)) issues.add(new FeedProblem("MISSING_DESCRIPTION", "MEDIUM", "Product description is required"));
        if (product.getPrice() == null || product.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            issues.add(new FeedProblem("INVALID_PRICE", "HIGH", "Price must be greater than zero"));
        }
        if (blank(product.getImageUrl())) issues.add(new FeedProblem("MISSING_IMAGE", "HIGH", "Main product image is required"));
        int identifiers = (blank(product.getBrand()) ? 0 : 1) + (blank(product.getGtin()) ? 0 : 1) + (blank(product.getMpn()) ? 0 : 1);
        if (identifiers < 2) issues.add(new FeedProblem("MISSING_IDENTIFIERS", "MEDIUM", "Provide at least two of brand, GTIN, and MPN"));
        if (blank(product.getCurrency()) || product.getCurrency().length() != 3) {
            issues.add(new FeedProblem("INVALID_CURRENCY", "HIGH", "A three-letter ISO currency code is required"));
        }
        if (product.getInventory() <= 0) issues.add(new FeedProblem("OUT_OF_STOCK", "LOW", "Product is currently unavailable"));
        return List.copyOf(issues);
    }

    static String optimizedTitle(Product product) {
        String title = product.getTitle() == null ? "" : product.getTitle().trim();
        if (!blank(product.getBrand()) && !title.toLowerCase().contains(product.getBrand().toLowerCase())) {
            title = product.getBrand().trim() + " " + title;
        }
        return title.length() <= 150 ? title : title.substring(0, 150).trim();
    }

    private static boolean blank(String value) { return value == null || value.isBlank(); }
}
