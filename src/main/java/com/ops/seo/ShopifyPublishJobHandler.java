package com.ops.seo;

import com.ops.core.job.Job;
import com.ops.core.job.JobHandler;
import com.ops.core.job.JobService;
import org.springframework.stereotype.Component;

@Component
public class ShopifyPublishJobHandler implements JobHandler {
    public static final String TYPE = "SHOPIFY_PUBLISH";
    private final ShopifyPublishingService publishingService;
    private final JobService jobService;
    public ShopifyPublishJobHandler(ShopifyPublishingService publishingService, JobService jobService) {
        this.publishingService = publishingService;
        this.jobService = jobService;
    }
    @Override public String jobType() { return TYPE; }
    @Override public void handle(Job job) {
        PublishPayload payload = jobService.payload(job, PublishPayload.class);
        publishingService.publishProductPage(payload.contentItemId(), payload.variantId());
    }
    public record PublishPayload(Long contentItemId, Long variantId) {}
}
