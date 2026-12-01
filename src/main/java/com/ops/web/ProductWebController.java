package com.ops.web;

import com.ops.modelhub.ContentType;
import com.ops.shopify.ProductService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/products")
public class ProductWebController {
    private final ProductService productService;
    public ProductWebController(ProductService productService) { this.productService = productService; }
    @GetMapping public String list(Model model) {
        model.addAttribute("products", productService.all());
        return "products/list";
    }
    @PostMapping("/sync") public String sync() {
        productService.requestSync();
        return "redirect:/products?sync=queued";
    }
}
