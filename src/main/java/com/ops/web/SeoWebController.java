package com.ops.web;

import com.ops.seo.SeoService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;

@Controller
@RequestMapping("/seo")
public class SeoWebController {
    private final SeoService seoService;
    public SeoWebController(SeoService seoService) { this.seoService = seoService; }
    @GetMapping public String list(Model model) {
        model.addAttribute("keywords", seoService.all());
        return "seo/list";
    }
    @PostMapping("/keywords") public String create(@RequestParam String phrase,
                                                    @RequestParam(required = false) String targetPage) {
        seoService.create(phrase, targetPage, "google");
        return "redirect:/seo";
    }
    @PostMapping("/keywords/{id}/generate") public String generate(@PathVariable Long id, @RequestParam String models) {
        var content = seoService.generate(id, Arrays.stream(models.split(",")).map(String::trim).filter(s -> !s.isBlank()).toList());
        return "redirect:/contents/" + content.getId();
    }
}
