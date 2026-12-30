package com.spendsense.ai.insight;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "ai_insights")
public class AiInsight {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 7)
    private String period;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "prompt_version", nullable = false, length = 64)
    private String promptVersion;

    @Column(nullable = false, length = 80)
    private String model;

    @Column(name = "is_fallback", nullable = false)
    private boolean fallback;

    @Column(name = "generated_at", nullable = false)
    private Instant generatedAt;

    protected AiInsight() {}

    public AiInsight(Long userId, String period, String content, String promptVersion, String model, boolean fallback) {
        this.userId = userId;
        this.period = period;
        this.content = content;
        this.promptVersion = promptVersion;
        this.model = model;
        this.fallback = fallback;
        this.generatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getPeriod() { return period; }
    public String getContent() { return content; }
    public String getPromptVersion() { return promptVersion; }
    public String getModel() { return model; }
    public boolean isFallback() { return fallback; }
    public Instant getGeneratedAt() { return generatedAt; }

    public void replace(String content, String promptVersion, String model, boolean fallback) {
        this.content = content;
        this.promptVersion = promptVersion;
        this.model = model;
        this.fallback = fallback;
        this.generatedAt = Instant.now();
    }
}
