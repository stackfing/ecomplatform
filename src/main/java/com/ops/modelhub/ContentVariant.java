package com.ops.modelhub;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "content_variant")
public class ContentVariant {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "content_item_id", nullable = false)
    private Long contentItemId;
    @Column(name = "model_name", nullable = false, length = 100)
    private String modelName;
    @Column(name = "generation_round", nullable = false)
    private int generationRound;
    @Column(nullable = false, columnDefinition = "longtext")
    private String body;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public Long getContentItemId() { return contentItemId; }
    public void setContentItemId(Long contentItemId) { this.contentItemId = contentItemId; }
    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }
    public int getGenerationRound() { return generationRound; }
    public void setGenerationRound(int generationRound) { this.generationRound = generationRound; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
    public Instant getCreatedAt() { return createdAt; }
}
