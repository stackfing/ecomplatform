package com.ops.modelhub;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "content_item")
public class ContentItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 500)
    private String title;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private ContentType type;
    @Column(name = "target_keyword", length = 500)
    private String targetKeyword;
    @Column(name = "target_page", length = 1000)
    private String targetPage;
    @Column(name = "product_id")
    private Long productId;
    @Column(name = "prompt_template_id", nullable = false)
    private Long promptTemplateId;
    @Column(name = "prompt_snapshot", nullable = false, columnDefinition = "text")
    private String promptSnapshot;
    @Column(name = "requested_models", nullable = false, columnDefinition = "json")
    private String requestedModels;
    @Column(name = "generation_round", nullable = false)
    private int generationRound = 1;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private ContentStatus status = ContentStatus.GENERATING;
    @Column(name = "selected_variant_id")
    private Long selectedVariantId;
    @Column(name = "selection_reason", columnDefinition = "text")
    private String selectionReason;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();
    @Column(name = "approved_at")
    private Instant approvedAt;
    @Column(name = "published_at")
    private Instant publishedAt;

    @PreUpdate void updateTimestamp() { updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public ContentType getType() { return type; }
    public void setType(ContentType type) { this.type = type; }
    public String getTargetKeyword() { return targetKeyword; }
    public void setTargetKeyword(String targetKeyword) { this.targetKeyword = targetKeyword; }
    public String getTargetPage() { return targetPage; }
    public void setTargetPage(String targetPage) { this.targetPage = targetPage; }
    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }
    public Long getPromptTemplateId() { return promptTemplateId; }
    public void setPromptTemplateId(Long promptTemplateId) { this.promptTemplateId = promptTemplateId; }
    public String getPromptSnapshot() { return promptSnapshot; }
    public void setPromptSnapshot(String promptSnapshot) { this.promptSnapshot = promptSnapshot; }
    public String getRequestedModels() { return requestedModels; }
    public void setRequestedModels(String requestedModels) { this.requestedModels = requestedModels; }
    public int getGenerationRound() { return generationRound; }
    public void setGenerationRound(int generationRound) { this.generationRound = generationRound; }
    public ContentStatus getStatus() { return status; }
    public void setStatus(ContentStatus status) { this.status = status; }
    public Long getSelectedVariantId() { return selectedVariantId; }
    public void setSelectedVariantId(Long selectedVariantId) { this.selectedVariantId = selectedVariantId; }
    public String getSelectionReason() { return selectionReason; }
    public void setSelectionReason(String selectionReason) { this.selectionReason = selectionReason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getApprovedAt() { return approvedAt; }
    public void setApprovedAt(Instant approvedAt) { this.approvedAt = approvedAt; }
    public Instant getPublishedAt() { return publishedAt; }
    public void setPublishedAt(Instant publishedAt) { this.publishedAt = publishedAt; }
}
