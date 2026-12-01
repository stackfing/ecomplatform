package com.ops.seo;

import com.ops.core.job.Job;
import com.ops.core.job.JobService;
import com.ops.core.job.JobTerminalFailureEvent;
import com.ops.modelhub.ContentItem;
import com.ops.modelhub.ContentStatus;
import com.ops.modelhub.ContentType;
import com.ops.modelhub.ContentVariant;
import com.ops.modelhub.ModelhubService;
import com.ops.shopify.ProductService;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShopifyPublishingService {
    private final ModelhubService modelhubService;
    private final ProductService productService;
    private final JobService jobService;
    private final com.ops.qc.QcService qcService;

    public ShopifyPublishingService(ModelhubService modelhubService, ProductService productService,
                                    JobService jobService, com.ops.qc.QcService qcService) {
        this.modelhubService = modelhubService;
        this.productService = productService;
        this.jobService = jobService;
        this.qcService = qcService;
    }

    @Transactional
    public Job requestPublish(Long contentId) {
        ContentItem content = modelhubService.get(contentId);
        validateProductTarget(content);
        if (content.getStatus() != ContentStatus.APPROVED) throw new IllegalStateException("Human approval is required before Shopify writeback");
        ContentVariant selected = modelhubService.selectedVariant(content);
        modelhubService.beginPublication(contentId, selected.getId());
        return jobService.enqueue(ShopifyPublishJobHandler.TYPE,
                new ShopifyPublishJobHandler.PublishPayload(contentId, selected.getId()),
                "publish:" + contentId + ":variant:" + selected.getId() + ":" + java.util.UUID.randomUUID(), 5);
    }

    public void publishProductPage(Long contentId, Long variantId) {
        ContentItem content = modelhubService.get(contentId);
        if (content.getStatus() == ContentStatus.PUBLISHED && variantId.equals(content.getSelectedVariantId())) return;
        validateProductTarget(content);
        if (content.getStatus() != ContentStatus.PUBLISHING) throw new IllegalStateException("Publication has not been queued for this content");
        ContentVariant selected = modelhubService.selectedVariant(content);
        if (!variantId.equals(selected.getId())) throw new IllegalStateException("The publishing variant has changed; queue a new publication");
        String sanitizedBody = qcService.sanitizeHtml(selected.getBody());
        String description = plainExcerpt(sanitizedBody, 300);
        productService.publishContent(content.getProductId(), content.getTitle(), sanitizedBody, content.getTitle(), description);
        modelhubService.markPublished(contentId, variantId);
    }

    @EventListener
    public void onTerminalFailure(JobTerminalFailureEvent event) {
        if (!ShopifyPublishJobHandler.TYPE.equals(event.job().getType())) return;
        ShopifyPublishJobHandler.PublishPayload payload = jobService.payload(event.job(), ShopifyPublishJobHandler.PublishPayload.class);
        modelhubService.publicationFailed(payload.contentItemId(), payload.variantId(), event.reason());
    }

    private void validateProductTarget(ContentItem content) {
        if (content.getType() != ContentType.PRODUCT_PAGE) throw new IllegalStateException("Only PRODUCT_PAGE content can be written to a Shopify product");
        if (content.getProductId() == null) throw new IllegalStateException("A Shopify product is required for product-page publishing");
    }

    private String plainExcerpt(String body, int maxLength) {
        String plain = body.replaceAll("<[^>]*>", " ").replaceAll("\\s+", " ").trim();
        return plain.length() <= maxLength ? plain : plain.substring(0, maxLength - 1) + "…";
    }
}
