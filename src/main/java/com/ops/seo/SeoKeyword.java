package com.ops.seo;

import jakarta.persistence.*;

@Entity
@Table(name = "keyword", uniqueConstraints = @UniqueConstraint(name = "uk_keyword_page_engine", columnNames = {"phrase", "target_page", "search_engine"}))
public class SeoKeyword {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 500)
    private String phrase;
    @Column(name = "target_page", length = 1000)
    private String targetPage;
    @Column(name = "search_engine", nullable = false, length = 40)
    private String searchEngine = "google";
    @Column(nullable = false, length = 8)
    private String language = "en";
    @Column(nullable = false, length = 30)
    private String status = "ACTIVE";

    public Long getId() { return id; }
    public String getPhrase() { return phrase; }
    public void setPhrase(String phrase) { this.phrase = phrase; }
    public String getTargetPage() { return targetPage; }
    public void setTargetPage(String targetPage) { this.targetPage = targetPage; }
    public String getSearchEngine() { return searchEngine; }
    public void setSearchEngine(String searchEngine) { this.searchEngine = searchEngine; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
