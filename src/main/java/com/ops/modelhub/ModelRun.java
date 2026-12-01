package com.ops.modelhub;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "model_run", uniqueConstraints = @UniqueConstraint(name = "uk_model_run_job", columnNames = "job_id"))
public class ModelRun {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "content_item_id", nullable = false)
    private Long contentItemId;
    @Column(name = "generation_round", nullable = false)
    private int generationRound;
    @Column(name = "variant_id", nullable = false)
    private Long variantId;
    @Column(name = "job_id", nullable = false)
    private Long jobId;
    @Column(name = "agent_client_id")
    private Long agentClientId;
    @Column(name = "model_name", nullable = false, length = 100)
    private String modelName;
    @Column(name = "prompt_template_version", nullable = false, length = 80)
    private String promptTemplateVersion;
    @Column(name = "input_hash", nullable = false, length = 64)
    private String inputHash;
    @Column(name = "duration_ms", nullable = false)
    private long durationMs;
    @Column(name = "token_count", nullable = false)
    private long tokenCount;
    @Column(nullable = false, precision = 14, scale = 6)
    private BigDecimal cost = BigDecimal.ZERO;
    @Column(nullable = false, length = 30)
    private String status = "COMPLETED";
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public Long getContentItemId() { return contentItemId; }
    public void setContentItemId(Long contentItemId) { this.contentItemId = contentItemId; }
    public int getGenerationRound() { return generationRound; }
    public void setGenerationRound(int generationRound) { this.generationRound = generationRound; }
    public Long getVariantId() { return variantId; }
    public void setVariantId(Long variantId) { this.variantId = variantId; }
    public Long getJobId() { return jobId; }
    public void setJobId(Long jobId) { this.jobId = jobId; }
    public Long getAgentClientId() { return agentClientId; }
    public void setAgentClientId(Long agentClientId) { this.agentClientId = agentClientId; }
    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }
    public String getPromptTemplateVersion() { return promptTemplateVersion; }
    public void setPromptTemplateVersion(String promptTemplateVersion) { this.promptTemplateVersion = promptTemplateVersion; }
    public String getInputHash() { return inputHash; }
    public void setInputHash(String inputHash) { this.inputHash = inputHash; }
    public long getDurationMs() { return durationMs; }
    public void setDurationMs(long durationMs) { this.durationMs = durationMs; }
    public long getTokenCount() { return tokenCount; }
    public void setTokenCount(long tokenCount) { this.tokenCount = tokenCount; }
    public BigDecimal getCost() { return cost; }
    public void setCost(BigDecimal cost) { this.cost = cost; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
}
