package com.ops.seo;

import com.ops.modelhub.ContentItem;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/seo")
public class SeoController {
    private final SeoService seoService;
    private final ShopifyPublishingService publishingService;

    public SeoController(SeoService seoService, ShopifyPublishingService publishingService) {
        this.seoService = seoService;
        this.publishingService = publishingService;
    }

    @PostMapping("/keywords")
    public SeoKeyword create(@RequestParam String phrase, @RequestParam(required = false) String targetPage,
                             @RequestParam(defaultValue = "google") String searchEngine) {
        return seoService.create(phrase, targetPage, searchEngine);
    }

    @GetMapping("/keywords")
    public List<SeoKeyword> keywords() { return seoService.all(); }

    @PostMapping("/keywords/{id}/generate")
    public ContentItem generate(@PathVariable Long id, @RequestParam List<String> models) {
        return seoService.generate(id, models);
    }

    @PostMapping("/keywords/{id}/ranks")
    public KeywordRank rank(@PathVariable Long id,
                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                            @RequestParam(required = false) String searchEngine,
                            @RequestParam(required = false) Integer position,
                            @RequestParam(defaultValue = "false") boolean indexed,
                            @RequestParam(defaultValue = "0") long clicks,
                            @RequestParam(defaultValue = "0") long impressions) {
        return seoService.recordRank(id, date, searchEngine, position, indexed, clicks, impressions);
    }

    @PostMapping("/contents/{id}/publish")
    public com.ops.core.job.Job publish(@PathVariable Long id) { return publishingService.requestPublish(id); }
}
