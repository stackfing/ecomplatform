package com.ops.qc;

import org.owasp.html.PolicyFactory;
import org.owasp.html.Sanitizers;
import org.springframework.stereotype.Service;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class QcService {
    private static final PolicyFactory SAFE_HTML = Sanitizers.FORMATTING.and(Sanitizers.BLOCKS)
            .and(Sanitizers.IMAGES).and(Sanitizers.LINKS).and(Sanitizers.TABLES);
    private final QcRuleRepository repository;

    public QcService(QcRuleRepository repository) {
        this.repository = repository;
    }

    public QcResult inspect(String content, List<String> publishedContents) {
        String safeContent = content == null ? "" : content;
        String normalized = safeContent.toLowerCase(Locale.ROOT);
        List<String> findings = new ArrayList<>();
        int aiHits = 0;
        for (QcRule rule : repository.findByEnabledTrue()) {
            if (!normalized.contains(rule.getPhrase().toLowerCase(Locale.ROOT))) continue;
            findings.add(rule.getType() + ": " + rule.getPhrase() + (rule.getMessage() == null ? "" : " — " + rule.getMessage()));
            if (rule.getType() == QcRule.RuleType.BANNED_WORD) {
                // A compliance hit is a hard rejection; scoring never overrides it.
            } else {
                aiHits++;
            }
        }
        boolean compliant = findings.stream().noneMatch(finding -> finding.startsWith("BANNED_WORD"));
        double duplicateRatio = publishedContents == null ? 0 : publishedContents.stream()
                .mapToDouble(other -> similarity(safeContent, other)).max().orElse(0);
        if (duplicateRatio >= 0.85) findings.add("DUPLICATE: similarity=" + Math.round(duplicateRatio * 100) + "%");
        double humanScore = clamp(100 - aiHits * 15 - Math.max(0, duplicateRatio - 0.6) * 100);
        return new QcResult(compliant, humanScore, duplicateRatio, List.copyOf(findings));
    }

    public String sanitizeHtml(String content) {
        return SAFE_HTML.sanitize(content == null ? "" : content);
    }

    static double similarity(String left, String right) {
        Set<String> a = shingles(left);
        Set<String> b = shingles(right);
        if (a.isEmpty() || b.isEmpty()) return 0;
        Set<String> intersection = new HashSet<>(a);
        intersection.retainAll(b);
        Set<String> union = new HashSet<>(a);
        union.addAll(b);
        return (double) intersection.size() / union.size();
    }

    private static Set<String> shingles(String text) {
        String plain = text == null ? "" : text.replaceAll("<[^>]*>", " ")
                .toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", "");
        Set<String> result = new HashSet<>();
        if (plain.length() < 5) {
            if (!plain.isBlank()) result.add(plain);
            return result;
        }
        for (int i = 0; i <= plain.length() - 5; i++) result.add(plain.substring(i, i + 5));
        return result;
    }

    private static double clamp(double score) { return Math.max(0, Math.min(100, score)); }
}
