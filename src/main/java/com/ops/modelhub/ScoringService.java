package com.ops.modelhub;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ops.qc.QcResult;
import com.ops.qc.QcService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class ScoringService {
    private final QcService qcService;
    private final ObjectMapper objectMapper;

    public ScoringService(QcService qcService, ObjectMapper objectMapper) {
        this.qcService = qcService;
        this.objectMapper = objectMapper;
    }

    public Evaluation score(ContentItem content, ContentVariant variant, List<String> publishedBodies) {
        String body = variant.getBody();
        QcResult qc = qcService.inspect(body, publishedBodies);
        double seo = seoScore(content.getTargetKeyword(), content.getTargetPage(), body);
        double geo = geoScore(body);
        double readability = readabilityScore(body);
        double compliance = qc.compliant() ? 100 : 0;
        double total = (qc.humanScore() + seo + geo + readability + compliance) / 5;

        Evaluation evaluation = new Evaluation();
        evaluation.setVariantId(variant.getId());
        evaluation.setEvaluatorType(Evaluation.EvaluatorType.AUTOMATIC);
        evaluation.setEvaluatorName("ops-heuristics-v1");
        evaluation.setHumanScore(qc.humanScore());
        evaluation.setSeoScore(seo);
        evaluation.setGeoScore(geo);
        evaluation.setReadabilityScore(readability);
        evaluation.setComplianceScore(compliance);
        evaluation.setTotalScore(total);
        evaluation.setCompliant(qc.compliant());
        List<String> comments = new ArrayList<>(qc.findings());
        comments.add("Automatic heuristic scores; factual claims require source review.");
        evaluation.setComments(String.join("\n", comments));
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("human", qc.humanScore());
        snapshot.put("seo", seo);
        snapshot.put("geo", geo);
        snapshot.put("readability", readability);
        snapshot.put("compliance", compliance);
        snapshot.put("total", total);
        snapshot.put("duplicateRatio", qc.duplicateRatio());
        snapshot.put("formula", "equal-weight-v1");
        try {
            evaluation.setScoreSnapshot(objectMapper.writeValueAsString(snapshot));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot store score snapshot", e);
        }
        return evaluation;
    }

    static double seoScore(String keywordText, String targetPage, String body) {
        String normalized = body.toLowerCase(Locale.ROOT);
        List<String> keywords = keywordText == null ? List.of() : java.util.Arrays.stream(keywordText.split(","))
                .map(String::trim).filter(value -> !value.isEmpty()).toList();
        double coverage = keywords.isEmpty() ? 70 : keywords.stream()
                .mapToDouble(keyword -> normalized.contains(keyword.toLowerCase(Locale.ROOT)) ? 1 : 0)
                .average().orElse(0) * 100;
        boolean headings = normalized.contains("<h2") || normalized.matches("(?m).*^#{2,3}\\s+.+$");
        boolean internalLink = normalized.contains("<a ") || normalized.contains("](") ||
                (targetPage != null && !targetPage.isBlank() && normalized.contains(targetPage.toLowerCase(Locale.ROOT)));
        return round(coverage * 0.7 + (headings ? 15 : 0) + (internalLink ? 15 : 0));
    }

    static double geoScore(String body) {
        String normalized = body.toLowerCase(Locale.ROOT);
        boolean definition = normalized.matches("(?s).*\\b(is|are|means|refers to|定义为|是指)\\b.*");
        boolean comparison = normalized.contains("<table") || normalized.lines().filter(line -> line.contains("|")).count() >= 3;
        boolean sourcedData = normalized.matches("(?s).*(\\d+(\\.\\d+)?\\s*%|\\$\\d+|according to|source:|数据来源|研究表明).*");
        boolean faq = normalized.contains("faq") || normalized.contains("frequently asked") || normalized.contains("常见问题") || normalized.contains("?");
        return (definition ? 25 : 0) + (comparison ? 25 : 0) + (sourcedData ? 25 : 0) + (faq ? 25 : 0);
    }

    static double readabilityScore(String body) {
        String plain = body.replaceAll("<[^>]*>", " ").replaceAll("\\s+", " ").trim();
        if (plain.isBlank()) return 0;
        String[] sentences = plain.split("[.!?。！？]+");
        List<Integer> lengths = java.util.Arrays.stream(sentences).map(String::trim).filter(s -> !s.isBlank())
                .map(s -> s.split("\\s+").length).toList();
        if (lengths.isEmpty()) return 50;
        double average = lengths.stream().mapToInt(Integer::intValue).average().orElse(0);
        long longSentences = lengths.stream().filter(length -> length > 35).count();
        double score = 100 - Math.abs(average - 20) * 1.5 - (double) longSentences / lengths.size() * 30;
        return round(Math.max(0, Math.min(100, score)));
    }

    private static double round(double value) { return Math.round(value * 100.0) / 100.0; }
}
