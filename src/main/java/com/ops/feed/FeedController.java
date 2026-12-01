package com.ops.feed;

import com.ops.core.job.Job;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/feed")
public class FeedController {
    private final FeedService feedService;
    public FeedController(FeedService feedService) { this.feedService = feedService; }

    @PostMapping("/scan")
    public Job scan() { return feedService.requestScan(); }
    @GetMapping("/issues")
    public List<FeedIssue> issues() { return feedService.openIssues(); }
    @PostMapping("/products/{id}/optimize")
    public void optimize(@PathVariable Long id) { feedService.optimizeProduct(id); }
    @PostMapping("/issues/{id}/resolve")
    public void resolve(@PathVariable Long id) { feedService.resolve(id); }
}
