package com.ops.modelhub;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "evaluation")
public class Evaluation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "variant_id", nullable = false)
    private Long variantId;
    @Enumerated(EnumType.STRING)
    @Column(name = "evaluator_type", nullable = false, length = 30)
    private EvaluatorType evaluatorType;
    @Column(name = "evaluator_name", nullable = false, length = 100)
    private String evaluatorName;
    @Column(name = "human_score", nullable = false)
    private double humanScore;
    @Column(name = "seo_score", nullable = false)
    private double seoScore;
    @Column(name = "geo_score", nullable = false)
    private double geoScore;
    @Column(name = "readability_score", nullable = false)
    private double readabilityScore;
    @Column(name = "compliance_score", nullable = false)
    private double complianceScore;
    @Column(name = "total_score", nullable = false)
    private double totalScore;
    @Column(nullable = false)
    private boolean compliant;
    @Column(columnDefinition = "text")
    private String comments;
    @Column(name = "score_snapshot", nullable = false, columnDefinition = "json")
    private String scoreSnapshot;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public enum EvaluatorType { AUTOMATIC, JUDGE_MODEL, HUMAN }

    public Long getId() { return id; }
    public Long getVariantId() { return variantId; }
    public void setVariantId(Long variantId) { this.variantId = variantId; }
    public EvaluatorType getEvaluatorType() { return evaluatorType; }
    public void setEvaluatorType(EvaluatorType evaluatorType) { this.evaluatorType = evaluatorType; }
    public String getEvaluatorName() { return evaluatorName; }
    public void setEvaluatorName(String evaluatorName) { this.evaluatorName = evaluatorName; }
    public double getHumanScore() { return humanScore; }
    public void setHumanScore(double humanScore) { this.humanScore = humanScore; }
    public double getSeoScore() { return seoScore; }
    public void setSeoScore(double seoScore) { this.seoScore = seoScore; }
    public double getGeoScore() { return geoScore; }
    public void setGeoScore(double geoScore) { this.geoScore = geoScore; }
    public double getReadabilityScore() { return readabilityScore; }
    public void setReadabilityScore(double readabilityScore) { this.readabilityScore = readabilityScore; }
    public double getComplianceScore() { return complianceScore; }
    public void setComplianceScore(double complianceScore) { this.complianceScore = complianceScore; }
    public double getTotalScore() { return totalScore; }
    public void setTotalScore(double totalScore) { this.totalScore = totalScore; }
    public boolean isCompliant() { return compliant; }
    public void setCompliant(boolean compliant) { this.compliant = compliant; }
    public String getComments() { return comments; }
    public void setComments(String comments) { this.comments = comments; }
    public String getScoreSnapshot() { return scoreSnapshot; }
    public void setScoreSnapshot(String scoreSnapshot) { this.scoreSnapshot = scoreSnapshot; }
    public Instant getCreatedAt() { return createdAt; }
}
