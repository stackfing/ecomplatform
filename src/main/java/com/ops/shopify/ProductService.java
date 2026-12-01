package com.ops.shopify;

import com.ops.core.audit.AuditService;
import com.ops.core.job.Job;
import com.ops.core.job.JobService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProductService {
    private final ProductRepository repository;
    private final ShopifyGateway gateway;
    private final JobService jobService;
    private final AuditService auditService;

    public ProductService(ProductRepository repository, ShopifyGateway gateway, JobService jobService, AuditService auditService) {
        this.repository = repository;
        this.gateway = gateway;
        this.jobService = jobService;
        this.auditService = auditService;
    }

    public Job requestSync() {
        return jobService.enqueue(ShopifySyncJobHandler.TYPE, java.util.Map.of(), "manual:shopify-sync:" + System.currentTimeMillis(), 3);
    }

    @Transactional
    public int synchronize() {
        List<ShopifyProductData> products = gateway.fetchProducts();
        products.forEach(this::upsert);
        auditService.record("system", "SHOPIFY_SYNC", "product", null, "count=" + products.size());
        return products.size();
    }

    @Transactional
    public Product upsert(ShopifyProductData data) {
        repository.upsertShopifyProduct(data.shopifyId(), data.title(), data.description(), data.sku(), data.price(),
                data.inventory(), data.status(), data.brand(), data.gtin(), data.mpn(), data.imageUrl(), java.time.Instant.now());
        return repository.findByShopifyId(data.shopifyId()).orElseThrow();
    }

    @Transactional
    public void optimizeFeedData(Long id, String feedTitle, String feedDescription) {
        Product product = get(id);
        product.setFeedTitle(feedTitle);
        product.setFeedDescription(feedDescription);
        auditService.record("admin", "FEED_OPTIMIZE", "product", id.toString(), "Local optimized fields updated");
    }

    @Transactional
    public void publishContent(Long id, String title, String bodyHtml, String seoTitle, String seoDescription) {
        Product product = get(id);
        gateway.updateProductContent(product.getShopifyId(), title, bodyHtml, seoTitle, seoDescription);
        product.setTitle(title);
        product.setDescription(bodyHtml);
        product.setSeoTitle(seoTitle);
        product.setSeoDescription(seoDescription);
        auditService.record("admin", "SHOPIFY_PUBLISH", "product", id.toString(), "Content written through Admin API");
    }

    public Product get(Long id) { return repository.findById(id).orElseThrow(() -> new EntityNotFoundException("Product not found: " + id)); }
    public List<Product> all() { return repository.findAll(); }
    public long count() { return repository.count(); }
}
