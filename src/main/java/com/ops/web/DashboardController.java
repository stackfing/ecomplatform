package com.ops.web;

import com.ops.core.job.JobService;
import com.ops.feed.FeedService;
import com.ops.modelhub.ModelhubService;
import com.ops.seo.SeoService;
import com.ops.shopify.ProductService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {
    private final ProductService products;
    private final SeoService seo;
    private final FeedService feed;
    private final ModelhubService modelhub;
    private final JobService jobs;

    public DashboardController(ProductService products, SeoService seo, FeedService feed, ModelhubService modelhub, JobService jobs) {
        this.products = products;
        this.seo = seo;
        this.feed = feed;
        this.modelhub = modelhub;
        this.jobs = jobs;
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        model.addAttribute("productCount", products.count());
        model.addAttribute("keywordCount", seo.count());
        model.addAttribute("openIssueCount", feed.openCount());
        model.addAttribute("contentCount", modelhub.count());
        model.addAttribute("runningJobs", jobs.runningCount());
        model.addAttribute("contents", modelhub.recent().stream().limit(8).toList());
        return "index";
    }
}
