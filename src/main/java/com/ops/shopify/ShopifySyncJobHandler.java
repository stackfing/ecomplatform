package com.ops.shopify;

import com.ops.core.job.Job;
import com.ops.core.job.JobHandler;
import org.springframework.stereotype.Component;

@Component
public class ShopifySyncJobHandler implements JobHandler {
    public static final String TYPE = "SHOPIFY_SYNC";
    private final ProductService productService;
    public ShopifySyncJobHandler(ProductService productService) { this.productService = productService; }
    @Override public String jobType() { return TYPE; }
    @Override public void handle(Job job) { productService.synchronize(); }
}
