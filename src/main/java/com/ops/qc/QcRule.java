package com.ops.qc;

import jakarta.persistence.*;

@Entity
@Table(name = "qc_rule")
public class QcRule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RuleType type;
    @Column(nullable = false, length = 300)
    private String phrase;
    @Column(nullable = false)
    private boolean enabled = true;
    @Column(length = 500)
    private String message;

    public enum RuleType { BANNED_WORD, AI_PHRASE }

    public Long getId() { return id; }
    public RuleType getType() { return type; }
    public void setType(RuleType type) { this.type = type; }
    public String getPhrase() { return phrase; }
    public void setPhrase(String phrase) { this.phrase = phrase; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
