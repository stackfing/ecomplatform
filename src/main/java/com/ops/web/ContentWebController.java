package com.ops.web;

import com.ops.modelhub.*;
import com.ops.shopify.ProductService;
import com.ops.seo.ShopifyPublishingService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Arrays;
import java.util.List;

@Controller
@RequestMapping("/contents")
public class ContentWebController {
    private static final List<ContentType> ARTICLE_TYPES = List.of(ContentType.BLOG, ContentType.SHORT_VIDEO_SCRIPT,
            ContentType.NOTE, ContentType.BRAND_OPINION);
    private static final List<ContentStatus> REVIEW_STATUSES = List.of(ContentStatus.FINALIZED, ContentStatus.REVIEW_REQUIRED);

    private final ModelhubService modelhubService;
    private final ProductService productService;
    private final ShopifyPublishingService publishingService;
    private final TextDiffService diffService = new TextDiffService();

    public ContentWebController(ModelhubService modelhubService, ProductService productService,
                                ShopifyPublishingService publishingService) {
        this.modelhubService = modelhubService;
        this.productService = productService;
        this.publishingService = publishingService;
    }

    @GetMapping public String list(@RequestParam(defaultValue = "all") String filter, Model model) {
        String selectedFilter = switch (filter) {
            case "articles", "products", "review", "attention", "approved" -> filter;
            default -> "all";
        };
        List<ContentItem> contents = modelhubService.recent().stream()
                .filter(item -> matchesFilter(item, selectedFilter)).toList();
        model.addAttribute("contents", contents);
        model.addAttribute("filteredCount", contents.size());
        model.addAttribute("filter", selectedFilter);
        model.addAttribute("filterTitle", filterTitle(selectedFilter));
        model.addAttribute("totalCount", modelhubService.count());
        model.addAttribute("articleCount", modelhubService.countByTypes(ARTICLE_TYPES));
        model.addAttribute("productPageCount", modelhubService.countByTypes(List.of(ContentType.PRODUCT_PAGE)));
        model.addAttribute("reviewCount", modelhubService.countByStatuses(REVIEW_STATUSES));
        model.addAttribute("attentionCount", modelhubService.countByStatuses(List.of(ContentStatus.NEEDS_ATTENTION)));
        model.addAttribute("approvedCount", modelhubService.countByStatuses(List.of(ContentStatus.APPROVED)));
        model.addAttribute("types", ContentType.values());
        model.addAttribute("products", productService.all());
        model.addAttribute("prompts", modelhubService.prompts());
        return "contents/list";
    }

    private static boolean matchesFilter(ContentItem item, String filter) {
        return switch (filter) {
            case "articles" -> ARTICLE_TYPES.contains(item.getType());
            case "products" -> item.getType() == ContentType.PRODUCT_PAGE;
            case "review" -> REVIEW_STATUSES.contains(item.getStatus());
            case "attention" -> item.getStatus() == ContentStatus.NEEDS_ATTENTION;
            case "approved" -> item.getStatus() == ContentStatus.APPROVED;
            default -> true;
        };
    }

    private static String filterTitle(String filter) {
        return switch (filter) {
            case "articles" -> "Articles";
            case "products" -> "Product pages";
            case "review" -> "Needs review";
            case "attention" -> "Needs attention";
            case "approved" -> "Approved content";
            default -> "Review inbox";
        };
    }

    @PostMapping public String create(@RequestParam String title, @RequestParam ContentType type,
                                      @RequestParam(required = false) String targetKeyword,
                                      @RequestParam(required = false) String targetPage,
                                      @RequestParam(required = false) Long productId,
                                      @RequestParam(required = false) Long promptTemplateId,
                                      @RequestParam String models) {
        List<String> modelList = Arrays.stream(models.split(",")).map(String::trim).filter(s -> !s.isBlank()).toList();
        ContentItem content = modelhubService.create(new CreateContentRequest(title, type, targetKeyword,
                targetPage, productId, promptTemplateId, modelList));
        return "redirect:/contents/" + content.getId();
    }

    @GetMapping("/{id}") public String detail(@PathVariable Long id, Model model) {
        ContentDetail detail = modelhubService.detail(id);
        model.addAttribute("detail", detail);
        model.addAttribute("content", detail.content());
        model.addAttribute("versions", detail.versions());
        VariantScoreView selected = detail.selected();
        VariantScoreView baseline = selected;
        if (baseline == null && detail.versions().size() > 1) baseline = detail.versions().get(1);
        VariantScoreView baselineForCompare = baseline;
        VariantScoreView compared = detail.versions().stream()
                .filter(view -> baselineForCompare == null || !view.variant().getId().equals(baselineForCompare.variant().getId()))
                .findFirst().orElse(null);
        model.addAttribute("compared", compared);
        if (baseline != null && compared != null) {
            model.addAttribute("diff", diffService.diff(baseline.variant().getBody(), compared.variant().getBody()));
        }
        return "contents/detail";
    }

    @PostMapping("/{id}/select") public String select(@PathVariable Long id, @RequestParam Long variantId,
                                                       @RequestParam(required = false) String reason, Principal principal) {
        modelhubService.selectVariant(id, variantId, principal.getName(), reason);
        return "redirect:/contents/" + id;
    }
    @PostMapping("/{id}/approve") public String approve(@PathVariable Long id, Principal principal) {
        modelhubService.approve(id, principal.getName()); return "redirect:/contents/" + id;
    }
    @PostMapping("/{id}/publish") public String publish(@PathVariable Long id) {
        publishingService.requestPublish(id);
        return "redirect:/contents/" + id + "?publish=queued";
    }
}
