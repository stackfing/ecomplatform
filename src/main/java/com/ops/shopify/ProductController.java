package com.ops.shopify;

import com.ops.core.job.Job;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final ProductService productService;
    public ProductController(ProductService productService) { this.productService = productService; }
    @GetMapping public List<Product> products() { return productService.all(); }
    @PostMapping("/sync") public Job sync() { return productService.requestSync(); }
}
