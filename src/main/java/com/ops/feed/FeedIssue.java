package com.ops.feed;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "feed_issue")
public class FeedIssue {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "product_id", nullable = false)
    private Long productId;
    @Column(nullable = false, length = 30)
    private String platform = "GOOGLE";
    @Column(name = "issue_type", nullable = false, length = 80)
    private String issueType;
    @Column(nullable = false, length = 20)
    private String severity;
    @Column(nullable = false, length = 1000)
    private String message;
    @Column(nullable = false, length = 20)
    private String status = "OPEN";
    @Column(name = "detected_at", nullable = false)
    private Instant detectedAt = Instant.now();
    @Column(name = "resolved_at")
    private Instant resolvedAt;

    public Long getId() { return id; }
    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }
    public String getPlatform() { return platform; }
    public void setPlatform(String platform) { this.platform = platform; }
    public String getIssueType() { return issueType; }
    public void setIssueType(String issueType) { this.issueType = issueType; }
    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getDetectedAt() { return detectedAt; }
    public Instant getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(Instant resolvedAt) { this.resolvedAt = resolvedAt; }
}
