package com.ops.modelhub;

import jakarta.persistence.*;

@Entity
@Table(name = "prompt_template", uniqueConstraints = @UniqueConstraint(name = "uk_prompt_purpose_version", columnNames = {"purpose", "version"}))
public class PromptTemplate {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 100)
    private String purpose;
    @Column(nullable = false, length = 40)
    private String version;
    @Column(nullable = false, columnDefinition = "text")
    private String body;
    @Column(nullable = false)
    private boolean enabled = true;

    public Long getId() { return id; }
    public String getPurpose() { return purpose; }
    public void setPurpose(String purpose) { this.purpose = purpose; }
    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
}
