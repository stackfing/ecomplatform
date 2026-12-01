package com.ops.modelhub;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "agent_client", uniqueConstraints = {
        @UniqueConstraint(name = "uk_agent_token", columnNames = "token_hash"),
        @UniqueConstraint(name = "uk_agent_name", columnNames = "name")
})
public class AgentClient {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 100)
    private String name;
    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;
    @Column(name = "model_name", nullable = false, length = 100)
    private String modelName;
    @Column(nullable = false)
    private boolean enabled = true;
    @Column(name = "last_heartbeat")
    private Instant lastHeartbeat;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getTokenHash() { return tokenHash; }
    public void setTokenHash(String tokenHash) { this.tokenHash = tokenHash; }
    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public Instant getLastHeartbeat() { return lastHeartbeat; }
    public void setLastHeartbeat(Instant lastHeartbeat) { this.lastHeartbeat = lastHeartbeat; }
    public Instant getCreatedAt() { return createdAt; }
}
