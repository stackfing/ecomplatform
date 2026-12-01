package com.ops.web;

import com.ops.feed.FeedService;
import com.ops.shopify.Product;
import com.ops.shopify.ProductService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.function.Function;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/feed")
public class FeedWebController {
    private final FeedService feedService;
    private final ProductService productService;
    public FeedWebController(FeedService feedService, ProductService productService) {
        this.feedService = feedService;
        this.productService = productService;
    }
    @GetMapping public String list(Model model) {
        model.addAttribute("issues", feedService.openIssues());
        model.addAttribute("products", productService.all().stream().collect(Collectors.toMap(Product::getId, Function.identity())));
        return "feed/list";
    }
    @PostMapping("/scan") public String scan() { feedService.requestScan(); return "redirect:/feed?scan=queued"; }
    @PostMapping("/products/{id}/optimize") public String optimize(@PathVariable Long id) {
        feedService.optimizeProduct(id); feedService.scanAll(); return "redirect:/feed";
    }
    @PostMapping("/issues/{id}/resolve") public String resolve(@PathVariable Long id) {
        feedService.resolve(id); return "redirect:/feed";
    }
}
